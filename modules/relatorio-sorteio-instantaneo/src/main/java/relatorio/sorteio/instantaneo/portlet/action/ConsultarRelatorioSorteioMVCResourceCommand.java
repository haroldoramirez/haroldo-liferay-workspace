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
import java.io.PrintWriter;
import java.util.Map;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

import relatorio.sorteio.instantaneo.constants.RelatorioSorteioInstantaneoPortletKeys;
import relatorio.sorteio.instantaneo.dto.CampanhaDetalhesDTO;
import relatorio.sorteio.instantaneo.dto.RelatorioSorteioConsultaDTO;
import relatorio.sorteio.instantaneo.service.CampanhaDetalhesGenerator;
import relatorio.sorteio.instantaneo.util.RequisicaoHashGenerator;
import relatorio.sorteio.instantaneo.validator.RelatorioSorteioValidator;

/**
 * ResourceCommand responsável por receber os parâmetros da consulta do
 * Relatório de Sorteio Instantâneo (Código da Campanha, Data de Início e
 * Data do Fim) enviados pelo front-end Angular 21, validar os campos no
 * backend e retornar a resposta em JSON.
 */
@Component(
	immediate = true,
	property = {
		"javax.portlet.name=" + RelatorioSorteioInstantaneoPortletKeys.RelatorioSorteioInstantaneoPortlet,
		"mvc.command.name=" + RelatorioSorteioInstantaneoPortletKeys.RESOURCE_CONSULTAR_RELATORIO
	},
	service = MVCResourceCommand.class
)
public class ConsultarRelatorioSorteioMVCResourceCommand
	extends BaseMVCResourceCommand {

	private static final Log _log = LogFactoryUtil.getLog(
		ConsultarRelatorioSorteioMVCResourceCommand.class);

	private static final long _SIMULATED_DELAY_MS = 1000L;

	private final CampanhaDetalhesGenerator _campanhaDetalhesGenerator =
		new CampanhaDetalhesGenerator();

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
		String requestHash = RequisicaoHashGenerator.gerarHash();

		try {
			long delayMs = getDelayMs();

			if (delayMs > 0) {
				Thread.sleep(delayMs);
			}

			String payload = StringUtil.read(
				resourceRequest.getPortletInputStream());

			if (Validator.isBlank(payload)) {
				payload = StringUtil.read(
					PortalUtil.getHttpServletRequest(
						resourceRequest).getInputStream());
			}

			if (Validator.isBlank(payload)) {
				writeJsonResponse(
					resourceResponse, HttpServletResponse.SC_BAD_REQUEST,
					buildErrorResponse(
						"Corpo da requisição vazio. Informe os filtros da consulta.",
						null, requestHash));

				return;
			}

			JSONObject requestJSON = JSONFactoryUtil.createJSONObject(payload);
			RelatorioSorteioConsultaDTO consultaDTO =
				RelatorioSorteioConsultaDTO.fromJSONObject(requestJSON);

			consultaDTO.setHash(requestHash);

			Map<String, String> validationErrors =
				RelatorioSorteioValidator.validate(consultaDTO);

			if (!validationErrors.isEmpty()) {
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();

				for (Map.Entry<String, String> entry :
						validationErrors.entrySet()) {

					errorsJSON.put(entry.getKey(), entry.getValue());
				}

				writeJsonResponse(
					resourceResponse, HttpServletResponse.SC_BAD_REQUEST,
					buildErrorResponse(
						"Existem campos inválidos na consulta enviada.",
						errorsJSON, requestHash));

				return;
			}

			CampanhaDetalhesDTO campanhaDetalhes =
				getCampanhaDetalhesGenerator().gerarDetalhes(
					consultaDTO.getCodigoCampanha());

			if (_log.isInfoEnabled()) {
				_log.info(
					"Consulta de relatório de sorteio instantâneo recebida [hash=" +
						requestHash + "]: " + consultaDTO + " -> " +
							campanhaDetalhes);
			}

			responseJSON.put("success", true);
			responseJSON.put(
				"message",
				"Consulta do relatório de sorteio instantâneo realizada com sucesso no backend Liferay!");
			responseJSON.put("hash", requestHash);
			responseJSON.put("dados", consultaDTO.toJSONObject());
			responseJSON.put("campanha", campanhaDetalhes.toJSONObject());

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (InterruptedException interruptedException) {
			Thread.currentThread().interrupt();

			_log.error(
				"Requisição interrompida durante o delay do ResourceCommand /relatorio/consultar [hash=" +
					requestHash + "]",
				interruptedException);

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
				buildErrorResponse(
					"Processamento interrompido no servidor.", null,
					requestHash));
		}
		catch (Exception exception) {
			_log.error(
				"Erro ao processar requisição do ResourceCommand /relatorio/consultar [hash=" +
					requestHash + "]",
				exception);

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
				buildErrorResponse(
					"Erro interno ao consultar o relatório de sorteio instantâneo no servidor.",
					null, requestHash));
		}
	}

	protected CampanhaDetalhesGenerator getCampanhaDetalhesGenerator() {
		return _campanhaDetalhesGenerator;
	}

	protected long getDelayMs() {
		return _SIMULATED_DELAY_MS;
	}

	private JSONObject buildErrorResponse(
		String message, JSONObject errorsJSON, String requestHash) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("success", false);
		jsonObject.put("message", message);
		jsonObject.put("hash", requestHash);

		if (errorsJSON != null) {
			jsonObject.put("errors", errorsJSON);
		}

		return jsonObject;
	}

	private void writeJsonResponse(
			ResourceResponse resourceResponse, int statusCode,
			JSONObject jsonObject)
		throws IOException {

		resourceResponse.setProperty(
			ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();

		writer.write(jsonObject.toString());
		writer.flush();
	}

}
