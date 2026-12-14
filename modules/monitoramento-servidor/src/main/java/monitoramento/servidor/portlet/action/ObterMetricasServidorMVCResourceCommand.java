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
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.service.ServerMetricsCollector;

import org.osgi.service.component.annotations.Component;

/**
 * ResourceCommand responsável por coletar e devolver em JSON as métricas em
 * tempo real do servidor Liferay/JVM para o painel Angular.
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

	private final ServerMetricsCollector _collector;

	public ObterMetricasServidorMVCResourceCommand() {
		this(new ServerMetricsCollector());
	}

	protected ObterMetricasServidorMVCResourceCommand(ServerMetricsCollector collector) {
		_collector = collector;
	}

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		try {
			String serverInfo = resolveServerInfo(resourceRequest);
			ServerMetricsDTO metrics = _collector.collect(serverInfo);

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
			responseJSON.put("success", true);
			responseJSON.put("message", "Métricas do servidor coletadas com sucesso.");
			responseJSON.put("metricas", metrics.toJSONObject());

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (Exception exception) {
			_log.error("Erro ao coletar métricas do servidor Liferay.", exception);

			JSONObject errorJSON = JSONFactoryUtil.createJSONObject();
			errorJSON.put("success", false);
			errorJSON.put("message", "Não foi possível coletar as métricas do servidor.");

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, errorJSON);
		}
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
