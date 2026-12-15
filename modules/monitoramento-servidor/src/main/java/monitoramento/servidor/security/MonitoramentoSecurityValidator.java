package monitoramento.servidor.security;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.portlet.PortletRequest;
import javax.portlet.PortletSession;
import javax.portlet.RenderRequest;
import javax.portlet.ResourceRequest;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Validador de segurança em múltiplas camadas para garantir que os endpoints
 * de monitoramento sejam acessados exclusivamente por usuários autenticados
 * no Liferay e a partir da própria página renderizada do portlet (bloqueando
 * chamadas diretas via Postman, curl, scripts ou navegação direta de URL).
 */
public class MonitoramentoSecurityValidator {

	public static final String HEADER_PAGE_TOKEN = "X-Monitoramento-Page-Token";
	public static final String HEADER_REQUESTED_WITH = "X-Requested-With";
	public static final String EXPECTED_REQUESTED_WITH = "XMLHttpRequest";
	public static final String HEADER_CLUSTER_CLIENT = "X-Monitoramento-Cluster-Client";
	public static final String EXPECTED_CLUSTER_CLIENT = "Liferay-Monitoramento-Fanout";

	public static final String SESSION_ATTR_TOKENS = "MONITORAMENTO_SERVIDOR_PAGE_TOKENS";
	public static final long TOKEN_TTL_MS = 2L * 60L * 60L * 1000L;
	public static final int MAX_TOKENS_PER_SESSION = 8;

	private static final SecureRandom _SECURE_RANDOM = new SecureRandom();

	private static final List<String> _BLOCKED_USER_AGENTS = List.of(
		"postman",
		"insomnia",
		"curl/",
		"httpie",
		"wget/",
		"python-requests",
		"python-urllib",
		"apache-httpclient",
		"okhttp",
		"java/",
		"go-http-client",
		"restsharp",
		"bruno");

	public String issuePageToken(RenderRequest renderRequest, long userId) {
		PortletSession session = renderRequest.getPortletSession(true);
		Map<String, Long> tokenMap = getOrCreateTokenMap(session);

		long now = System.currentTimeMillis();
		pruneExpiredTokens(tokenMap, now);
		enforceMaxTokens(tokenMap);

		byte[] bytes = new byte[32];
		_SECURE_RANDOM.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

		tokenMap.put(buildScopedKey(userId, token), now + TOKEN_TTL_MS);
		return token;
	}

	public ValidationResult validateResourceRequest(
		ResourceRequest request, boolean requirePost) {

		if (requirePost) {
			String method = request.getMethod();
			if (method == null || !"POST".equalsIgnoreCase(method.trim())) {
				return ValidationResult.denied(
					HttpServletResponse.SC_METHOD_NOT_ALLOWED,
					"Método HTTP não permitido para esta operação.");
			}
		}

		// Camada 1: Usuário autenticado e ativo no Liferay
		ThemeDisplay themeDisplay = (ThemeDisplay) request.getAttribute(WebKeys.THEME_DISPLAY);
		if (themeDisplay == null || !themeDisplay.isSignedIn()) {
			return ValidationResult.denied(
				HttpServletResponse.SC_UNAUTHORIZED,
				"Acesso negado: é necessário estar autenticado no portal.");
		}

		User user = themeDisplay.getUser();
		if (user == null || user.isGuestUser() || !user.isActive()) {
			return ValidationResult.denied(
				HttpServletResponse.SC_UNAUTHORIZED,
				"Acesso negado: usuário autenticado inválido ou inativo.");
		}

		// Camada 2: Bloqueio explícito de ferramentas externas (Postman, curl, Insomnia, etc.)
		String userAgent = getHeader(request, "User-Agent");
		if (isBlockedClientUserAgent(userAgent)) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: chamadas diretas por clientes HTTP externos não são permitidas.");
		}

		// Camada 3: Cabeçalho X-Requested-With obrigatório (chamada AJAX da tela)
		String requestedWith = getHeader(request, HEADER_REQUESTED_WITH);
		if (requestedWith == null || !EXPECTED_REQUESTED_WITH.equalsIgnoreCase(requestedWith.trim())) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: a requisição deve ser originada pela tela do portlet.");
		}

		// Camada 4: Fetch Metadata (bloqueia navegação direta pela barra de endereços e cross-site)
		String secFetchSite = getHeader(request, "Sec-Fetch-Site");
		if (secFetchSite != null && !secFetchSite.trim().isEmpty() &&
			!"same-origin".equalsIgnoreCase(secFetchSite.trim())) {

			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: origem da requisição incompatível (Sec-Fetch-Site).");
		}

		String secFetchMode = getHeader(request, "Sec-Fetch-Mode");
		if (secFetchMode != null && "navigate".equalsIgnoreCase(secFetchMode.trim())) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: acesso direto via navegação de URL não é permitido.");
		}

		String secFetchDest = getHeader(request, "Sec-Fetch-Dest");
		if (secFetchDest != null && !secFetchDest.trim().isEmpty() &&
			!"empty".equalsIgnoreCase(secFetchDest.trim())) {

			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: destino da requisição inválido (Sec-Fetch-Dest).");
		}

		// Camada 5: Validação estrita de mesma origem (Origin / Referer / Sec-Fetch-Site)
		String expectedHost = resolveExpectedHost(request);
		String origin = getHeader(request, "Origin");
		String referer = getHeader(request, "Referer");

		boolean hasValidSameOrigin = false;

		if (origin != null && !origin.trim().isEmpty()) {
			if (!matchesExpectedHost(origin.trim(), expectedHost)) {
				return ValidationResult.denied(
					HttpServletResponse.SC_FORBIDDEN,
					"Acesso negado: cabeçalho Origin fora do domínio do portal.");
			}
			hasValidSameOrigin = true;
		}

		if (referer != null && !referer.trim().isEmpty()) {
			if (!matchesExpectedHost(referer.trim(), expectedHost)) {
				return ValidationResult.denied(
					HttpServletResponse.SC_FORBIDDEN,
					"Acesso negado: cabeçalho Referer fora do domínio do portal.");
			}
			hasValidSameOrigin = true;
		}

		if ("same-origin".equalsIgnoreCase(secFetchSite != null ? secFetchSite.trim() : "")) {
			hasValidSameOrigin = true;
		}

		if (!hasValidSameOrigin) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: origem da página não verificada (Origin/Referer ausente).");
		}

		// Camada 6: Token efêmero da página vinculado à sessão do usuário autenticado
		String providedToken = getHeader(request, HEADER_PAGE_TOKEN);
		if (providedToken == null || providedToken.trim().isEmpty()) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: token de segurança da página ausente.");
		}

		PortletSession session = request.getPortletSession(false);
		if (!validateAndRefreshSessionToken(session, user.getUserId(), providedToken.trim())) {
			return ValidationResult.denied(
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: token da página inválido ou expirado. Recarregue a página.");
		}

		return ValidationResult.allowed();
	}

	public static boolean isBlockedClientUserAgent(String userAgent) {
		if (userAgent == null || userAgent.trim().isEmpty()) {
			return true;
		}
		String lower = userAgent.trim().toLowerCase(Locale.ROOT);
		for (String blocked : _BLOCKED_USER_AGENTS) {
			if (lower.contains(blocked)) {
				return true;
			}
		}
		return false;
	}

	private boolean validateAndRefreshSessionToken(
		PortletSession session, long userId, String providedToken) {

		if (session == null) {
			return false;
		}

		Object attr = session.getAttribute(SESSION_ATTR_TOKENS);
		if (!(attr instanceof Map<?, ?>)) {
			return false;
		}

		@SuppressWarnings("unchecked")
		Map<String, Long> tokenMap = (Map<String, Long>) attr;

		long now = System.currentTimeMillis();
		pruneExpiredTokens(tokenMap, now);

		String expectedKey = buildScopedKey(userId, providedToken);
		byte[] expectedBytes = expectedKey.getBytes(StandardCharsets.UTF_8);

		String matchedKey = null;
		for (Map.Entry<String, Long> entry : tokenMap.entrySet()) {
			Long expiresAt = entry.getValue();
			if (expiresAt == null || expiresAt < now) {
				continue;
			}
			byte[] candidateBytes = entry.getKey().getBytes(StandardCharsets.UTF_8);
			if (MessageDigest.isEqual(expectedBytes, candidateBytes)) {
				matchedKey = entry.getKey();
			}
		}

		if (matchedKey != null) {
			tokenMap.put(matchedKey, now + TOKEN_TTL_MS);
			return true;
		}

		return false;
	}

	@SuppressWarnings("unchecked")
	private Map<String, Long> getOrCreateTokenMap(PortletSession session) {
		Object existing = session.getAttribute(SESSION_ATTR_TOKENS);
		if (existing instanceof ConcurrentHashMap<?, ?>) {
			return (Map<String, Long>) existing;
		}
		Map<String, Long> created = new ConcurrentHashMap<>();
		session.setAttribute(SESSION_ATTR_TOKENS, created);
		return created;
	}

	private void pruneExpiredTokens(Map<String, Long> tokenMap, long now) {
		tokenMap.entrySet().removeIf(entry -> entry.getValue() == null || entry.getValue() < now);
	}

	private void enforceMaxTokens(Map<String, Long> tokenMap) {
		while (tokenMap.size() >= MAX_TOKENS_PER_SESSION) {
			String oldestKey = null;
			long oldestExp = Long.MAX_VALUE;
			for (Map.Entry<String, Long> entry : tokenMap.entrySet()) {
				long exp = entry.getValue() != null ? entry.getValue() : 0L;
				if (exp < oldestExp) {
					oldestExp = exp;
					oldestKey = entry.getKey();
				}
			}
			if (oldestKey == null) {
				break;
			}
			tokenMap.remove(oldestKey);
		}
	}

	private String buildScopedKey(long userId, String token) {
		return userId + ":" + token;
	}

	private String resolveExpectedHost(PortletRequest request) {
		String forwardedHost = getHeader(request, "X-Forwarded-Host");
		if (forwardedHost != null && !forwardedHost.trim().isEmpty()) {
			String firstHost = forwardedHost.split(",")[0].trim();
			return extractHostOnly(firstHost);
		}

		String hostHeader = getHeader(request, "Host");
		if (hostHeader != null && !hostHeader.trim().isEmpty()) {
			return extractHostOnly(hostHeader.trim());
		}

		String serverName = request.getServerName();
		return serverName != null ? serverName.trim().toLowerCase(Locale.ROOT) : "";
	}

	private static String extractHostOnly(String hostWithOptionalPort) {
		try {
			URI uri = URI.create("http://" + hostWithOptionalPort);
			if (uri.getHost() != null) {
				return uri.getHost().toLowerCase(Locale.ROOT);
			}
		}
		catch (Exception ignored) {
			// Fallback simples
		}
		int colon = hostWithOptionalPort.indexOf(':');
		String raw = colon > 0 ? hostWithOptionalPort.substring(0, colon) : hostWithOptionalPort;
		return raw.toLowerCase(Locale.ROOT);
	}

	private static boolean matchesExpectedHost(String urlValue, String expectedHost) {
		if (expectedHost == null || expectedHost.isEmpty()) {
			return false;
		}
		try {
			URI uri = URI.create(urlValue);
			String host = uri.getHost();
			return host != null && expectedHost.equalsIgnoreCase(host.trim());
		}
		catch (Exception ignored) {
			return false;
		}
	}

	protected String getHeader(PortletRequest request, String name) {
		String value = request.getProperty(name);
		if (value != null) {
			return value;
		}
		try {
			HttpServletRequest httpRequest = PortalUtil.getHttpServletRequest(request);
			if (httpRequest != null) {
				return httpRequest.getHeader(name);
			}
		}
		catch (Throwable ignored) {
			// Execução fora do container Liferay (ex.: testes unitários)
		}
		return null;
	}

	public static final class ValidationResult {

		private final boolean allowed;
		private final int statusCode;
		private final String message;

		private ValidationResult(boolean allowed, int statusCode, String message) {
			this.allowed = allowed;
			this.statusCode = statusCode;
			this.message = message;
		}

		public static ValidationResult allowed() {
			return new ValidationResult(true, HttpServletResponse.SC_OK, "");
		}

		public static ValidationResult denied(int statusCode, String message) {
			return new ValidationResult(false, statusCode, message);
		}

		public boolean isAllowed() {
			return allowed;
		}

		public int getStatusCode() {
			return statusCode;
		}

		public String getMessage() {
			return message;
		}

	}

}
