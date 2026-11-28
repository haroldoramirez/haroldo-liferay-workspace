package autenticidade.de.documentos.portlet.action;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;
import autenticidade.de.documentos.dto.ValidacaoDocumentoDTO;
import autenticidade.de.documentos.service.TurnstileVerificationResult;
import autenticidade.de.documentos.service.TurnstileVerifier;
import autenticidade.de.documentos.validator.AutenticidadeDocumentoValidator;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.upload.UploadPortletRequest;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

/**
 * ResourceCommand dedicado ao formulário "Validação de Documento" (Aba 1).
 * Valida o token Cloudflare Turnstile e o documento PDF enviado pelo front-end
 * Angular, retornando os metadados e hash SHA-256 em JSON.
 */
@Component(
	immediate = true, property = {
	"javax.portlet.name=" + AutenticidadeDeDocumentosPortletKeys.AutenticidadeDeDocumentosPortlet,
	"mvc.command.name=" + AutenticidadeDeDocumentosPortletKeys.RESOURCE_VALIDAR_DOCUMENTO }, 
	service = MVCResourceCommand.class
)
public class ValidarDocumentoMVCResourceCommand extends BaseMVCResourceCommand {
	
	private static final Log _log = LogFactoryUtil.getLog(ValidarDocumentoMVCResourceCommand.class);
	
	private static final String _FIELD_ARQUIVO = "arquivo";
	private static final String _FIELD_TURNSTILE_TOKEN = "turnstileToken";
	private static final long _SIMULATED_DELAY_MS = 1000L;
	private final TurnstileVerifier _turnstileVerifier = new TurnstileVerifier();

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse) throws Exception {

		try {
			
			long delayMs = getDelayMs();
			
			if (delayMs > 0) {
				Thread.sleep(delayMs);
			}

			UploadedDocument uploadedDocument = readUploadedDocument(resourceRequest, resourceResponse.getNamespace());

			if (uploadedDocument == null) {
				
				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("Nenhum arquivo PDF foi enviado para validação.", null));
				return;
				
			}

			String turnstileToken = uploadedDocument.getTurnstileToken();
			
			if (Validator.isBlank(turnstileToken)) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();
				errorsJSON.put("turnstileToken", "Confirme a verificação de segurança (CAPTCHA) antes de consultar.");

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("Confirme a verificação de segurança (CAPTCHA) antes de consultar.", errorsJSON));
				
				return;
				
			}

			Map<String, String> validationErrors = AutenticidadeDocumentoValidator.validatePdf(uploadedDocument.getFileName(), uploadedDocument.getContentType(), uploadedDocument.getContent());

			if (!validationErrors.isEmpty()) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();

				for (Map.Entry<String, String> entry : validationErrors.entrySet()) {

					errorsJSON.put(entry.getKey(), entry.getValue());
				}

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("O arquivo enviado não é um documento PDF válido.", errorsJSON));
				
				return;
				
			}

			TurnstileVerificationResult captchaResult = getTurnstileVerifier().verify(turnstileToken, resolveRemoteIp(resourceRequest));

			if (!captchaResult.isValid()) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();
				errorsJSON.put("turnstileToken", captchaResult.getErrorMessage());

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse(captchaResult.getErrorMessage(), errorsJSON));
				
				return;
				
			}

			String hashSha256 = computeSha256(uploadedDocument.getContent());
			
			String contentType = Validator.isNotNull(uploadedDocument.getContentType())
					? uploadedDocument.getContentType()
					: "application/pdf";

			ValidacaoDocumentoDTO dto = new ValidacaoDocumentoDTO(uploadedDocument.getFileName().trim(), contentType, uploadedDocument.getContent().length, hashSha256);

			if (_log.isInfoEnabled()) {
				_log.info("Documento PDF validado com sucesso: " + dto);
			}
			
			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();

			responseJSON.put("success", true);
			responseJSON.put("message", "Documento PDF recebido e validado com sucesso no backend Liferay!");
			responseJSON.put("dados", dto.toJSONObject());

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
			
		} catch (InterruptedException interruptedException) {
			
			Thread.currentThread().interrupt();
			_log.error("Requisição interrompida durante o delay do ResourceCommand /documento/validar", interruptedException);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, buildErrorResponse("Processamento interrompido no servidor.", null));
			
		} catch (Exception exception) {
			
			_log.error("Erro ao processar requisição do ResourceCommand /documento/validar", exception);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, buildErrorResponse("Erro interno ao validar o documento no servidor.", null));
			
		}
		
	}

	protected UploadedDocument readUploadedDocument(ResourceRequest resourceRequest, String namespace) throws IOException {

		UploadPortletRequest uploadRequest = PortalUtil.getUploadPortletRequest(resourceRequest);

		String fieldName = _FIELD_ARQUIVO;

		if (Validator.isBlank(uploadRequest.getFileName(fieldName)) && Validator.isNotNull(namespace)) {

			String namespacedField = namespace + _FIELD_ARQUIVO;
			if (Validator.isNotNull(uploadRequest.getFileName(namespacedField))) {

				fieldName = namespacedField;
			}
		}

		String turnstileToken = uploadRequest.getParameter(_FIELD_TURNSTILE_TOKEN);
		
		if (Validator.isBlank(turnstileToken) && Validator.isNotNull(namespace)) {

			turnstileToken = uploadRequest.getParameter(namespace + _FIELD_TURNSTILE_TOKEN);
			
		}

		String fileName = uploadRequest.getFileName(fieldName);
		String contentType = uploadRequest.getContentType(fieldName);
		File file = uploadRequest.getFile(fieldName);

		if ((file == null) || !file.exists()) {
			return null;
		}

		byte[] content = Files.readAllBytes(file.toPath());

		return new UploadedDocument(fileName, contentType, content, turnstileToken);
		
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

	private String computeSha256(byte[] content) throws NoSuchAlgorithmException {

		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		
		byte[] hashBytes = digest.digest(content);
		
		StringBuilder sb = new StringBuilder(hashBytes.length * 2);

		for (byte b : hashBytes) {
			sb.append(String.format("%02x", b));
		}

		return sb.toString();
		
	}

	private void writeJsonResponse(ResourceResponse resourceResponse, int statusCode, JSONObject jsonObject) throws IOException {

		resourceResponse.setProperty(ResourceResponse.HTTP_STATUS_CODE, String.valueOf(statusCode));
		resourceResponse.setContentType(ContentTypes.APPLICATION_JSON);
		resourceResponse.setCharacterEncoding("UTF-8");

		PrintWriter writer = resourceResponse.getWriter();
		writer.write(jsonObject.toString());
		writer.flush();
		
	}

	protected static final class UploadedDocument {

		private final String _fileName;
		private final String _contentType;
		private final byte[] _content;
		private final String _turnstileToken;

		protected UploadedDocument(String fileName, String contentType, byte[] content, String turnstileToken) {

			_fileName = fileName;
			_contentType = contentType;
			_content = content;
			_turnstileToken = turnstileToken;
		}

		protected String getFileName() {
			return _fileName;
		}

		protected String getContentType() {
			return _contentType;
		}

		protected byte[] getContent() {
			return _content;
		}

		protected String getTurnstileToken() {
			return _turnstileToken;
		}

	}

}