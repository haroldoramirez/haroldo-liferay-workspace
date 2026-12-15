package monitoramento.servidor.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import java.util.HashMap;
import java.util.Map;

import javax.portlet.PortletSession;
import javax.portlet.RenderRequest;
import javax.portlet.ResourceRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.security.MonitoramentoSecurityValidator.ValidationResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MonitoramentoSecurityValidatorTest {

	private MonitoramentoSecurityValidator validator;
	private PortletSession session;
	private Map<String, Object> sessionAttrs;

	@BeforeEach
	void setUp() {
		validator = new MonitoramentoSecurityValidator();
		session = mock(PortletSession.class);
		sessionAttrs = new HashMap<>();

		doAnswer(inv -> {
			sessionAttrs.put(inv.getArgument(0), inv.getArgument(1));
			return null;
		}).when(session).setAttribute(any(String.class), any());

		when(session.getAttribute(any(String.class))).thenAnswer(
			inv -> sessionAttrs.get(inv.getArgument(0)));
	}

	@Test
	void devePermitirRequisicaoAutenticadaOriginadaDaPropriaPagina() {
		String token = emitirTokenParaUsuario(101L);
		ResourceRequest req = criarRequisicaoValida(101L, token, "GET");

		ValidationResult result = validator.validateResourceRequest(req, false);

		assertTrue(result.isAllowed());
		assertEquals(HttpServletResponse.SC_OK, result.getStatusCode());
	}

	@Test
	void deveNegar401QuandoUsuarioNaoEstiverAutenticado() {
		ResourceRequest req = mock(ResourceRequest.class);
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		when(req.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(false);

		ValidationResult result = validator.validateResourceRequest(req, false);

		assertFalse(result.isAllowed());
		assertEquals(HttpServletResponse.SC_UNAUTHORIZED, result.getStatusCode());
	}

	@Test
	void deveNegar403ParaChamadasViaPostmanOuCurl() {
		String token = emitirTokenParaUsuario(101L);
		ResourceRequest postmanReq = criarRequisicaoValida(101L, token, "GET");
		when(postmanReq.getProperty("User-Agent")).thenReturn("PostmanRuntime/7.40.0");

		ValidationResult postmanResult = validator.validateResourceRequest(postmanReq, false);
		assertFalse(postmanResult.isAllowed());
		assertEquals(HttpServletResponse.SC_FORBIDDEN, postmanResult.getStatusCode());

		ResourceRequest curlReq = criarRequisicaoValida(101L, token, "GET");
		when(curlReq.getProperty("User-Agent")).thenReturn("curl/8.7.1");

		ValidationResult curlResult = validator.validateResourceRequest(curlReq, false);
		assertFalse(curlResult.isAllowed());
		assertEquals(HttpServletResponse.SC_FORBIDDEN, curlResult.getStatusCode());
	}

	@Test
	void deveNegar403SemCabecalhoXRequestedWith() {
		String token = emitirTokenParaUsuario(101L);
		ResourceRequest req = criarRequisicaoValida(101L, token, "GET");
		when(req.getProperty(MonitoramentoSecurityValidator.HEADER_REQUESTED_WITH)).thenReturn(null);

		ValidationResult result = validator.validateResourceRequest(req, false);

		assertFalse(result.isAllowed());
		assertEquals(HttpServletResponse.SC_FORBIDDEN, result.getStatusCode());
	}

	@Test
	void deveNegar403ParaNavegacaoDiretaOuOrigemExterna() {
		String token = emitirTokenParaUsuario(101L);

		ResourceRequest navReq = criarRequisicaoValida(101L, token, "GET");
		when(navReq.getProperty("Sec-Fetch-Mode")).thenReturn("navigate");
		assertFalse(validator.validateResourceRequest(navReq, false).isAllowed());

		ResourceRequest crossReq = criarRequisicaoValida(101L, token, "GET");
		when(crossReq.getProperty("Referer")).thenReturn("https://outro-dominio.com/teste");
		assertFalse(validator.validateResourceRequest(crossReq, false).isAllowed());
	}

	@Test
	void deveNegar403ParaTokenDaPaginaInvalidoOuDeOutroUsuario() {
		String tokenUsuario101 = emitirTokenParaUsuario(101L);

		ResourceRequest wrongToken = criarRequisicaoValida(101L, "token-forjado", "GET");
		assertFalse(validator.validateResourceRequest(wrongToken, false).isAllowed());

		ResourceRequest otherUser = criarRequisicaoValida(202L, tokenUsuario101, "GET");
		assertFalse(validator.validateResourceRequest(otherUser, false).isAllowed());
	}

	@Test
	void deveNegar405QuandoOperacaoExigirPostEFoiChamadaComGet() {
		String token = emitirTokenParaUsuario(101L);
		ResourceRequest req = criarRequisicaoValida(101L, token, "GET");

		ValidationResult result = validator.validateResourceRequest(req, true);

		assertFalse(result.isAllowed());
		assertEquals(HttpServletResponse.SC_METHOD_NOT_ALLOWED, result.getStatusCode());
	}

	private String emitirTokenParaUsuario(long userId) {
		RenderRequest renderRequest = mock(RenderRequest.class);
		when(renderRequest.getPortletSession(true)).thenReturn(session);
		String token = validator.issuePageToken(renderRequest, userId);
		assertNotNull(token);
		assertFalse(token.isEmpty());
		return token;
	}

	private ResourceRequest criarRequisicaoValida(long userId, String token, String method) {
		ResourceRequest req = mock(ResourceRequest.class);
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);

		when(req.getMethod()).thenReturn(method);
		when(req.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(themeDisplay);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.getUserId()).thenReturn(userId);
		when(user.isGuestUser()).thenReturn(false);
		when(user.isActive()).thenReturn(true);
		when(req.getPortletSession(false)).thenReturn(session);
		when(req.getServerName()).thenReturn("portal.empresa.com");
		when(req.getProperty("Host")).thenReturn("portal.empresa.com:8080");
		when(req.getProperty("User-Agent")).thenReturn("Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/131.0");
		when(req.getProperty(eq(MonitoramentoSecurityValidator.HEADER_REQUESTED_WITH)))
			.thenReturn("XMLHttpRequest");
		when(req.getProperty("Sec-Fetch-Site")).thenReturn("same-origin");
		when(req.getProperty("Sec-Fetch-Mode")).thenReturn("cors");
		when(req.getProperty("Sec-Fetch-Dest")).thenReturn("empty");
		when(req.getProperty("Referer")).thenReturn("https://portal.empresa.com/web/guest/monitoramento");
		when(req.getProperty(eq(MonitoramentoSecurityValidator.HEADER_PAGE_TOKEN))).thenReturn(token);

		return req;
	}

}
