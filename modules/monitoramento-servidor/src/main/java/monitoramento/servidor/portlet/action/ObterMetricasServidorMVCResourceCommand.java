package monitoramento.servidor.portlet.action;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.IOException;
import java.io.PrintWriter;

import javax.portlet.PortletContext;
import javax.portlet.PortletSession;
import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.dto.ClusterMetricsDTO.NodeSnapshotDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;
import monitoramento.servidor.security.MonitoramentoSecurityValidator.ValidationResult;
import monitoramento.servidor.service.ClusterHttpMetricsClient;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * ResourceCommand responsável por coletar e devolver em JSON as métricas em
 * tempo real do servidor (ou de todos os nós do cluster via fan-out HTTP) para
 * o painel Angular.
 */
@Component(
	immediate = true,
	property = {
		"javax.portlet.name=" + MonitoramentoServidorPortletKeys.MONITORAMENTO_SERVIDOR,
		"mvc.command.name=" + MonitoramentoServidorPortletKeys.RESOURCE_OBTER_METRICAS
	},
	service = MVCResourceCommand.class
)
public class ObterMetricasServidorMVCResourceCommand extends BaseMVCResourceCommand {

	private static final Log _log = LogFactoryUtil.getLog(ObterMetricasServidorMVCResourceCommand.class);

	@Reference
	private ClusterHttpMetricsClient _clusterClient;

	private final MonitoramentoSecurityValidator _securityValidator;

	public ObterMetricasServidorMVCResourceCommand() {
		this(null, new MonitoramentoSecurityValidator());
	}

	protected ObterMetricasServidorMVCResourceCommand(ClusterHttpMetricsClient clusterClient) {
		this(clusterClient, new MonitoramentoSecurityValidator());
	}

	protected ObterMetricasServidorMVCResourceCommand(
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

		ValidationResult validation = _securityValidator.validateResourceRequest(resourceRequest, false);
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
			ClusterMetricsDTO cluster = client.collectClusterMetrics(serverInfo);

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
			responseJSON.put("success", true);
			responseJSON.put("message", "Métricas do servidor coletadas com sucesso.");
			responseJSON.put("cluster", cluster.toJSONObject());

			JSONObject primaryMetrics = findFirstOnlineMetrics(cluster);
			if (primaryMetrics != null) {
				responseJSON.put("metricas", primaryMetrics);
			}

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (Exception exception) {
			_log.error("Erro ao coletar métricas do servidor/cluster Liferay.", exception);

			JSONObject errorJSON = JSONFactoryUtil.createJSONObject();
			errorJSON.put("success", false);
			errorJSON.put("message", "Não foi possível coletar as métricas do servidor.");

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, errorJSON);
		}
	}

	private JSONObject findFirstOnlineMetrics(ClusterMetricsDTO cluster) {
		for (NodeSnapshotDTO node : cluster.getNos()) {
			if (node.isOnline() && node.getMetricasJson() != null) {
				return node.getMetricasJson();
			}
		}
		return null;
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
		resourceResponse.setProperty("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
		resourceResponse.setProperty("Pragma", "no-cache");
		resourceResponse.setProperty("Expires", "0");
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();
		writer.write(jsonObject.toString());
		writer.flush();
	}

}
