package monitoramento.servidor.servlet;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.servlet.Servlet;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;
import monitoramento.servidor.service.ServerMetricsCollector;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * Endpoint HTTP interno (OSGi HTTP Whiteboard) exposto em cada nó Liferay sob
 * /o/monitoramento-servidor-node/metrics (GET) e
 * /o/monitoramento-servidor-node/gc (POST), em prefixo separado do
 * Web-ContextPath do portlet para evitar colisão com o WAB.
 */
@Component(
	immediate = true,
	property = {
		"osgi.http.whiteboard.context.path=/",
		"osgi.http.whiteboard.servlet.name=monitoramento.servidor.node.servlet",
		"osgi.http.whiteboard.servlet.pattern=/monitoramento-servidor-node/*"
	},
	service = Servlet.class
)
public class MonitoramentoNodeServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final Log _log = LogFactoryUtil.getLog(MonitoramentoNodeServlet.class);

	@Reference
	private MonitoramentoServidorConfigurationProvider _configurationProvider;

	private final ServerMetricsCollector _collector;

	public MonitoramentoNodeServlet() {
		this(new ServerMetricsCollector(), null);
	}

	protected MonitoramentoNodeServlet(
		ServerMetricsCollector collector,
		MonitoramentoServidorConfigurationProvider configurationProvider) {

		_collector = collector;
		_configurationProvider = configurationProvider;
	}

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
		throws IOException {

		if (!authorize(request, response)) {
			return;
		}

		String pathInfo = request.getPathInfo();
		String requestUri = request.getRequestURI();
		boolean isMetricsPath =
			pathInfo == null ||
			pathInfo.equals("/") ||
			pathInfo.equals("/metrics") ||
			(requestUri != null && requestUri.endsWith("/metrics"));

		if (!isMetricsPath) {
			writeError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint interno não encontrado.");
			return;
		}

		try {
			ServerMetricsDTO metrics = _collector.collect(resolveServerInfo(request));

			JSONObject payload = JSONFactoryUtil.createJSONObject();
			payload.put("success", true);
			payload.put("message", "Métricas locais coletadas com sucesso.");
			payload.put("metricas", metrics.toJSONObject());

			writeJson(response, HttpServletResponse.SC_OK, payload);
		}
		catch (Exception exception) {
			_log.error("Erro no endpoint interno de métricas do nó.", exception);
			writeError(
				response,
				HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
				"Falha ao coletar métricas locais do nó.");
		}
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
		throws IOException {

		if (!authorize(request, response)) {
			return;
		}

		String pathInfo = request.getPathInfo();
		String requestUri = request.getRequestURI();
		boolean isGcPath =
			"/gc".equals(pathInfo) ||
			(requestUri != null && requestUri.endsWith("/gc"));

		if (!isGcPath) {
			writeError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint interno não encontrado.");
			return;
		}

		try {
			long heapAntes = _collector.getCurrentHeapUsedBytes();

			requestGarbageCollection();

			ServerMetricsDTO metrics = _collector.collect(resolveServerInfo(request));
			long heapDepois = metrics.getMemoria().getHeap().getUsadoBytes();
			long memoriaLiberada = Math.max(0L, heapAntes - heapDepois);

			JSONObject payload = JSONFactoryUtil.createJSONObject();
			payload.put("success", true);
			payload.put("message", "Solicitação de Garbage Collection concluída no nó.");
			payload.put("heapAntesBytes", heapAntes);
			payload.put("heapDepoisBytes", heapDepois);
			payload.put("memoriaLiberadaBytes", memoriaLiberada);
			payload.put("metricas", metrics.toJSONObject());

			writeJson(response, HttpServletResponse.SC_OK, payload);
		}
		catch (Exception exception) {
			_log.error("Erro ao solicitar GC no endpoint interno do nó.", exception);
			writeError(
				response,
				HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
				"Falha ao solicitar Garbage Collection no nó.");
		}
	}

	protected void requestGarbageCollection() {
		System.gc();
	}

	private boolean authorize(HttpServletRequest request, HttpServletResponse response)
		throws IOException {

		String clusterClientHeader = request.getHeader(
			MonitoramentoSecurityValidator.HEADER_CLUSTER_CLIENT);

		if (clusterClientHeader == null ||
			!MonitoramentoSecurityValidator.EXPECTED_CLUSTER_CLIENT.equals(clusterClientHeader.trim())) {

			writeError(
				response,
				HttpServletResponse.SC_FORBIDDEN,
				"Acesso negado: endpoint reservado exclusivamente para comunicação interna do cluster.");
			return false;
		}

		String expectedToken = _configurationProvider != null
			? _configurationProvider.getTokenAutenticacao()
			: "";

		if (expectedToken == null || expectedToken.isEmpty()) {
			if (isLoopbackAddress(request.getRemoteAddr())) {
				return true;
			}
			writeError(
				response,
				HttpServletResponse.SC_FORBIDDEN,
				"Token de autenticação do cluster não configurado no nó.");
			return false;
		}

		String providedToken = request.getHeader(
			MonitoramentoServidorConfigurationProvider.HEADER_TOKEN);

		if (providedToken == null || !constantTimeEquals(expectedToken, providedToken.trim())) {
			writeError(
				response,
				HttpServletResponse.SC_UNAUTHORIZED,
				"Token de autenticação inválido para o endpoint interno de monitoramento.");
			return false;
		}

		return true;
	}

	private static boolean constantTimeEquals(String expected, String provided) {
		return MessageDigest.isEqual(
			expected.getBytes(StandardCharsets.UTF_8),
			provided.getBytes(StandardCharsets.UTF_8));
	}

	private static boolean isLoopbackAddress(String remoteAddr) {
		return "127.0.0.1".equals(remoteAddr) ||
			"::1".equals(remoteAddr) ||
			"0:0:0:0:0:0:0:1".equals(remoteAddr);
	}

	private String resolveServerInfo(HttpServletRequest request) {
		try {
			ServletContext context = request.getServletContext();
			if (context != null) {
				return context.getServerInfo();
			}
		}
		catch (Exception ignored) {
			// Fallback tratado no coletor
		}
		return null;
	}

	private void writeError(HttpServletResponse response, int statusCode, String message)
		throws IOException {

		JSONObject error = JSONFactoryUtil.createJSONObject();
		error.put("success", false);
		error.put("message", message);
		writeJson(response, statusCode, error);
	}

	private void writeJson(HttpServletResponse response, int statusCode, JSONObject json)
		throws IOException {

		response.setStatus(statusCode);
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setContentType(ContentTypes.APPLICATION_JSON);
		response.setCharacterEncoding("UTF-8");

		PrintWriter writer = response.getWriter();
		writer.write(json.toString());
		writer.flush();
	}

}
