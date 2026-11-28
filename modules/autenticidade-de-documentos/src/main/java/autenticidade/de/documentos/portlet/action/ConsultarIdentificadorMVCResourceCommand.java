package autenticidade.de.documentos.portlet.action;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;
import autenticidade.de.documentos.dto.IdentificadorArquivoDTO;
import autenticidade.de.documentos.service.TurnstileVerificationResult;
import autenticidade.de.documentos.service.TurnstileVerifier;
import autenticidade.de.documentos.validator.AutenticidadeDocumentoValidator;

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
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

/**
 * ResourceCommand dedicado ao formulário "Identificador do Arquivo" (Aba 2).
 * Recebe Código Verificador, Código CRC e token Cloudflare Turnstile em JSON,
 * valida todos os campos e o CAPTCHA no backend e retorna a resposta em JSON.
 */
@Component(
	immediate = true, 
	property = {
		"javax.portlet.name=" + AutenticidadeDeDocumentosPortletKeys.AutenticidadeDeDocumentosPortlet,
		"mvc.command.name=" + AutenticidadeDeDocumentosPortletKeys.RESOURCE_CONSULTAR_IDENTIFICADOR }, 
	service = MVCResourceCommand.class
)
public class ConsultarIdentificadorMVCResourceCommand extends BaseMVCResourceCommand {
	
	private static final Log _log = LogFactoryUtil.getLog(ConsultarIdentificadorMVCResourceCommand.class);
	
	private static final long _SIMULATED_DELAY_MS = 1000L;
	private final TurnstileVerifier _turnstileVerifier = new TurnstileVerifier();

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse) throws Exception {
		
		//CSRF(Cross-Site Request Forgery) - O próprio Liferay Portal gerencia isso automaticamente;
		//Mas podemos reforçar para deixar mais complexo;

		JSONObject responseJSON = JSONFactoryUtil.createJSONObject();

		try {
			
			long delayMs = getDelayMs();
			
			if (delayMs > 0) {
				Thread.sleep(delayMs);
			}

			String payload = StringUtil.read(resourceRequest.getPortletInputStream());

			if (Validator.isBlank(payload)) {
				payload = StringUtil.read(PortalUtil.getHttpServletRequest(resourceRequest).getInputStream());
			}

			if (Validator.isBlank(payload)) {
				
				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse(
						"Corpo da requisição vazio. Informe o Código Verificador e o Código CRC.", null));
				return;
				
			}

			JSONObject requestJSON = JSONFactoryUtil.createJSONObject(payload);
			IdentificadorArquivoDTO dto = IdentificadorArquivoDTO.fromJSONObject(requestJSON);
			String turnstileToken = requestJSON.getString("turnstileToken", "").trim();

			Map<String, String> validationErrors = AutenticidadeDocumentoValidator.validateIdentificador(dto);

			if (Validator.isBlank(turnstileToken)) {
				validationErrors.put("turnstileToken", "Confirme a verificação de segurança (CAPTCHA) antes de consultar.");
			}

			if (!validationErrors.isEmpty()) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();

				for (Map.Entry<String, String> entry : validationErrors.entrySet()) {

					errorsJSON.put(entry.getKey(), entry.getValue());
				}

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("Existem campos inválidos na consulta do identificador.", errorsJSON));
				
				return;
			}

			TurnstileVerificationResult captchaResult = getTurnstileVerifier().verify(turnstileToken, resolveRemoteIp(resourceRequest));

			if (!captchaResult.isValid()) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();
				errorsJSON.put("turnstileToken", captchaResult.getErrorMessage());

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse(captchaResult.getErrorMessage(), errorsJSON));
				return;
				
			}

			if (_log.isInfoEnabled()) {
				_log.info("Consulta de identificador recebida: " + dto);
			}

			responseJSON.put("success", true);
			responseJSON.put("message", "Identificador do arquivo consultado com sucesso no backend Liferay!");
			responseJSON.put("dados", dto.toJSONObject());

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
			
		} catch (InterruptedException interruptedException) {
			
			Thread.currentThread().interrupt();
			_log.error("Requisição interrompida durante o delay do ResourceCommand /documento/identificador",
					interruptedException);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					buildErrorResponse("Processamento interrompido no servidor.", null));
			
		} catch (Exception exception) {
			
			_log.error("Erro ao processar requisição do ResourceCommand /documento/identificador", exception);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
					buildErrorResponse("Erro interno ao consultar o identificador do arquivo no servidor.", null));
			
		}
		
	}

	protected String resolveRemoteIp(ResourceRequest resourceRequest) {
		
		try {
			
			HttpServletRequest httpRequest = PortalUtil.getHttpServletRequest(resourceRequest);
			return httpRequest != null ? httpRequest.getRemoteAddr() : null;
			
		} catch (Throwable ignored) {
			return null;
		}
		
	}

	protected TurnstileVerifier getTurnstileVerifier() {
		return _turnstileVerifier;
	}

	protected long getDelayMs() {
		return _SIMULATED_DELAY_MS;
	}

	private JSONObject buildErrorResponse(String message, JSONObject errorsJSON) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("success", false);
		jsonObject.put("message", message);

		if (errorsJSON != null) {
			jsonObject.put("errors", errorsJSON);
		}

		return jsonObject;
	}

	private void writeJsonResponse(ResourceResponse resourceResponse, int statusCode, JSONObject jsonObject) throws IOException {

		resourceResponse.setProperty(ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();
		writer.write(jsonObject.toString());
		writer.flush();
		
	}

}