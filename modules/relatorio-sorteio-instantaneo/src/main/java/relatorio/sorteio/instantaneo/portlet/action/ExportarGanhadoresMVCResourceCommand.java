package relatorio.sorteio.instantaneo.portlet.action;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

import relatorio.sorteio.instantaneo.constants.RelatorioSorteioInstantaneoPortletKeys;
import relatorio.sorteio.instantaneo.dto.GanhadorDTO;
import relatorio.sorteio.instantaneo.dto.RelatorioSorteioConsultaDTO;
import relatorio.sorteio.instantaneo.service.GanhadoresGenerator;
import relatorio.sorteio.instantaneo.service.GanhadoresXlsxExporter;
import relatorio.sorteio.instantaneo.validator.AutenticacaoValidator;
import relatorio.sorteio.instantaneo.validator.RelatorioSorteioValidator;

/**
 * ResourceCommand responsável por gerar e retornar o arquivo XLSX com a lista
 * de ganhadores da campanha consultada.
 */
@Component(
	immediate = true, property = {
	"javax.portlet.name=" + RelatorioSorteioInstantaneoPortletKeys.RelatorioSorteioInstantaneoPortlet,
	"mvc.command.name=" + RelatorioSorteioInstantaneoPortletKeys.RESOURCE_EXPORTAR_GANHADORES 
	}, 
	service = MVCResourceCommand.class
)
public class ExportarGanhadoresMVCResourceCommand extends BaseMVCResourceCommand {
	
	private static final Log _log = LogFactoryUtil.getLog(ExportarGanhadoresMVCResourceCommand.class);

	private static final String _CONTENT_TYPE_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
	private static final int _DEFAULT_QUANTIDADE_GANHADORES = 25;

	private final GanhadoresGenerator _ganhadoresGenerator = new GanhadoresGenerator();
	private final GanhadoresXlsxExporter _xlsxExporter = new GanhadoresXlsxExporter();

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse) throws Exception {

		try {
			
			if (!AutenticacaoValidator.isUsuarioAutenticado(resourceRequest)) {
				_log.warn("Tentativa de acesso não autenticado ao ResourceCommand /relatorio/exportar-ganhadores.");
				writeJsonError(resourceResponse, HttpServletResponse.SC_UNAUTHORIZED, "Acesso negado. É necessário estar autenticado para exportar os ganhadores.");
				return;
			}

			String payload = StringUtil.read(resourceRequest.getPortletInputStream());

			if (Validator.isBlank(payload)) {
				payload = StringUtil.read(PortalUtil.getHttpServletRequest(resourceRequest).getInputStream());
			}

			if (Validator.isBlank(payload)) {
				writeJsonError(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, "Corpo da requisição vazio. Informe os dados da campanha para exportação.");
				return;
			}

			JSONObject requestJSON = JSONFactoryUtil.createJSONObject(payload);
			RelatorioSorteioConsultaDTO filtro = RelatorioSorteioConsultaDTO.fromJSONObject(requestJSON);

			Map<String, String> validationErrors = RelatorioSorteioValidator.validate(filtro);

			if (!validationErrors.isEmpty()) {
				
				writeJsonError(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, "Parâmetros inválidos para exportação dos ganhadores.");
				return;
				
			}

			int quantidadePremiados = requestJSON.has("quantidadePremiados")
					? requestJSON.getInt("quantidadePremiados", 0)
					: _DEFAULT_QUANTIDADE_GANHADORES;

			List<GanhadorDTO> ganhadores = getGanhadoresGenerator().gerarGanhadores(filtro.getCodigoCampanha(),
					filtro.getDataInicio(), filtro.getDataFim(), quantidadePremiados);

			byte[] xlsxBytes = getXlsxExporter().exportar(ganhadores);

			String fileName = "ganhadores-campanha-" + filtro.getCodigoCampanha() + ".xlsx";

			if (_log.isInfoEnabled()) {
				_log.info("Exportação XLSX gerada para campanha " + filtro.getCodigoCampanha() + " (" + ganhadores.size() + " ganhadores).");
			}

			resourceResponse.setProperty(ResourceResponse.HTTP_STATUS_CODE, String.valueOf(HttpServletResponse.SC_OK));
			resourceResponse.setContentType(_CONTENT_TYPE_XLSX);
			resourceResponse.setProperty("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
			resourceResponse.setContentLength(xlsxBytes.length);

			OutputStream outputStream = resourceResponse.getPortletOutputStream();

			outputStream.write(xlsxBytes);
			outputStream.flush();
			
		} catch (Exception exception) {
			
			_log.error("Erro ao exportar lista de ganhadores em XLSX no ResourceCommand /relatorio/exportar-ganhadores", exception);
			writeJsonError(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro interno ao gerar o arquivo XLSX de ganhadores.");
			
		}
		
	}

	protected GanhadoresGenerator getGanhadoresGenerator() {
		return _ganhadoresGenerator;
	}

	protected GanhadoresXlsxExporter getXlsxExporter() {
		return _xlsxExporter;
	}

	private void writeJsonError(ResourceResponse resourceResponse, int statusCode, String message) throws IOException {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("success", false);
		jsonObject.put("message", message);

		resourceResponse.setProperty(ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();

		writer.write(jsonObject.toString());
		writer.flush();
	}

}