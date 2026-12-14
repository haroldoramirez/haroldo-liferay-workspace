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
 * ResourceCommand para solicitar manualmente uma coleta de lixo (Garbage
 * Collection) na JVM e retornar o comparativo de memória Heap antes e depois.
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

	private final ServerMetricsCollector _collector;

	public ExecutarGcMVCResourceCommand() {
		this(new ServerMetricsCollector());
	}

	protected ExecutarGcMVCResourceCommand(ServerMetricsCollector collector) {
		_collector = collector;
	}

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		try {
			long heapAntes = _collector.getCurrentHeapUsedBytes();

			requestGarbageCollection();

			String serverInfo = resolveServerInfo(resourceRequest);
			ServerMetricsDTO metrics = _collector.collect(serverInfo);

			long heapDepois = metrics.getMemoria().getHeap().getUsadoBytes();
			long memoriaLiberada = Math.max(0L, heapAntes - heapDepois);

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
			responseJSON.put("success", true);
			responseJSON.put("message", "Solicitação de Garbage Collection concluída.");
			responseJSON.put("heapAntesBytes", heapAntes);
			responseJSON.put("heapDepoisBytes", heapDepois);
			responseJSON.put("memoriaLiberadaBytes", memoriaLiberada);
			responseJSON.put("metricas", metrics.toJSONObject());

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

	protected void requestGarbageCollection() {
		System.gc();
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
