package monitoramento.servidor.portlet.action;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.portlet.PortletContext;
import javax.portlet.PortletSession;
import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;
import monitoramento.servidor.security.MonitoramentoSecurityValidator.ValidationResult;
import monitoramento.servidor.service.ClusterHttpMetricsClient;
import monitoramento.servidor.service.ClusterHttpMetricsClient.GcExecutionResult;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * ResourceCommand para solicitar manualmente uma coleta de lixo (Garbage
 * Collection) na JVM local ou em um nó específico do cluster configurado via
 * fan-out HTTP.
 */
@Component(
	immediate = true,
	property = {
		"javax.portlet.name=" + MonitoramentoServidorPortletKeys.MONITORAMENTO_SERVIDOR,
		"mvc.command.name=" + MonitoramentoServidorPortletKeys.RESOURCE_EXECUTAR_GC
	},
	service = MVCResourceCommand.class
)
public class ExecutarGcMVCResourceCommand extends BaseMVCResourceCommand {

	private static final Log _log = LogFactoryUtil.getLog(ExecutarGcMVCResourceCommand.class);

	@Reference
	private ClusterHttpMetricsClient _clusterClient;

	private final MonitoramentoSecurityValidator _securityValidator;

	public ExecutarGcMVCResourceCommand() {
		this(null, new MonitoramentoSecurityValidator());
	}

	protected ExecutarGcMVCResourceCommand(ClusterHttpMetricsClient clusterClient) {
		this(clusterClient, new MonitoramentoSecurityValidator());
	}

	protected ExecutarGcMVCResourceCommand(
		ClusterHttpMetricsClient clusterClient,
		MonitoramentoSecurityValidator securityValidator) {

		_clusterClient = clusterClient;
		_securityValidator = securityValidator != null
			? securityValidator
			: new MonitoramentoSecurityValidator();
	}

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ValidationResult validation = _securityValidator.validateResourceRequest(resourceRequest, true);
		if (!validation.isAllowed()) {
			JSONObject deniedJSON = JSONFactoryUtil.createJSONObject();
			deniedJSON.put("success", false);
			deniedJSON.put("message", validation.getMessage());

			writeJsonResponse(resourceResponse, validation.getStatusCode(), deniedJSON);
			return;
		}

		try {
			ClusterHttpMetricsClient client = _clusterClient != null
				? _clusterClient
				: new ClusterHttpMetricsClient();

			String serverInfo = resolveServerInfo(resourceRequest);
			String targetNodeId = resolveNodeId(resourceRequest);

			GcExecutionResult result = client.executeGcOnNode(targetNodeId, serverInfo);

			if (!result.isSuccess()) {
				JSONObject errorJSON = JSONFactoryUtil.createJSONObject();
				errorJSON.put("success", false);
				errorJSON.put("message", result.getMessage());

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_GATEWAY, errorJSON);
				return;
			}

			ClusterMetricsDTO updatedCluster = client.collectClusterMetrics(serverInfo);

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
			responseJSON.put("success", true);
			responseJSON.put("nodeId", result.getNodeId());
			responseJSON.put("nodeNome", result.getNodeNome());
			responseJSON.put("message", result.getMessage());
			responseJSON.put("heapAntesBytes", result.getHeapAntesBytes());
			responseJSON.put("heapDepoisBytes", result.getHeapDepoisBytes());
			responseJSON.put("memoriaLiberadaBytes", result.getMemoriaLiberadaBytes());
			responseJSON.put("cluster", updatedCluster.toJSONObject());
			if (result.getMetricasJson() != null) {
				responseJSON.put("metricas", result.getMetricasJson());
			}

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (Exception exception) {
			_log.error("Erro ao solicitar Garbage Collection na JVM.", exception);

			JSONObject errorJSON = JSONFactoryUtil.createJSONObject();
			errorJSON.put("success", false);
			errorJSON.put("message", "Não foi possível solicitar Garbage Collection no servidor.");

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, errorJSON);
		}
	}

	protected String resolveNodeId(ResourceRequest resourceRequest) {
		String param = resourceRequest.getParameter("nodeId");
		if (param != null && !param.trim().isEmpty()) {
			return param.trim();
		}

		try {
			InputStream inputStream = resourceRequest.getPortletInputStream();
			if (inputStream == null) {
				return "";
			}
			StringBuilder sb = new StringBuilder();
			try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

				String line;
				while ((line = reader.readLine()) != null) {
					sb.append(line);
				}
			}
			String body = sb.toString().trim();
			if (body.startsWith("{")) {
				JSONObject bodyJson = JSONFactoryUtil.createJSONObject(body);
				return bodyJson.getString("nodeId", "").trim();
			}
		}
		catch (Exception ignored) {
			// Sem corpo JSON ou corpo vazio
		}
		return "";
	}

	private String resolveServerInfo(ResourceRequest resourceRequest) {
		try {
			PortletSession session = resourceRequest.getPortletSession(false);
			if (session != null) {
				PortletContext context = session.getPortletContext();
				if (context != null) {
					return context.getServerInfo();
				}
			}
		}
		catch (Exception ignored) {
			// Fallback tratado pelo coletor
		}
		return null;
	}

	private void writeJsonResponse(
			ResourceResponse resourceResponse, int statusCode, JSONObject jsonObject)
		throws IOException {

		resourceResponse.setProperty(ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setProperty("Cache-Control", "no-store, no-cache, must-revalidate");
		resourceResponse.setProperty("Pragma", "no-cache");
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();
		writer.write(jsonObject.toString());
		writer.flush();
	}

}
