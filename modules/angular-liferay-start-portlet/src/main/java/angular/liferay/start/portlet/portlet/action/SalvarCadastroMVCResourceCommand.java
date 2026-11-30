package angular.liferay.start.portlet.portlet.action;

import angular.liferay.start.portlet.constants.AngularLiferayStartPortletKeys;
import angular.liferay.start.portlet.dto.CadastroDTO;
import angular.liferay.start.portlet.util.RequisicaoHashGenerator;
import angular.liferay.start.portlet.validator.CadastroValidator;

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

/**
 * ResourceCommand responsável por receber o CadastroDTO enviado pelo front-end
 * Angular 21, validar os campos no backend e retornar uma resposta JSON.
 */
@Component(
	immediate = true, 
	property = {
		"javax.portlet.name=" + AngularLiferayStartPortletKeys.AngularLiferayStartPortlet, 
		"mvc.command.name=" + AngularLiferayStartPortletKeys.RESOURCE_SALVAR_CADASTRO 
	}, 
	service = MVCResourceCommand.class
)
public class SalvarCadastroMVCResourceCommand extends BaseMVCResourceCommand {
	
	private static final Log _log = LogFactoryUtil.getLog(SalvarCadastroMVCResourceCommand.class);
	
	private static final long _SIMULATED_DELAY_MS = 3000L;

	@Override
	protected void doServeResource(ResourceRequest resourceRequest, ResourceResponse resourceResponse) throws Exception {

		JSONObject responseJSON = JSONFactoryUtil.createJSONObject();
		String requestHash = RequisicaoHashGenerator.gerarHash();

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
				
				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("Corpo da requisição vazio. Envie o JSON do cadastro.", null, requestHash));
				return;
				
			}

			JSONObject requestJSON = JSONFactoryUtil.createJSONObject(payload);
			CadastroDTO cadastroDTO = CadastroDTO.fromJSONObject(requestJSON);
			cadastroDTO.setHash(requestHash);

			Map<String, String> validationErrors = CadastroValidator.validate(cadastroDTO);

			if (!validationErrors.isEmpty()) {
				
				JSONObject errorsJSON = JSONFactoryUtil.createJSONObject();
				
				for (Map.Entry<String, String> entry : validationErrors.entrySet()) {

					errorsJSON.put(entry.getKey(), entry.getValue());
				}

				writeJsonResponse(resourceResponse, HttpServletResponse.SC_BAD_REQUEST, buildErrorResponse("Existem campos inválidos no cadastro enviado.", errorsJSON, requestHash));
				
				return;
				
			}

			if (_log.isInfoEnabled()) {
				_log.info("CadastroDTO recebido com sucesso [hash=" + requestHash + "]: " + cadastroDTO);
			}

			responseJSON.put("success", true);
			responseJSON.put("message", "Cadastro recebido e validado com sucesso no backend Liferay!");
			responseJSON.put("hash", requestHash);
			responseJSON.put("dados", cadastroDTO.toJSONObject());

			writeJsonResponse(resourceResponse, HttpServletResponse.SC_OK, responseJSON);
			
		} catch (InterruptedException interruptedException) {
			
			Thread.currentThread().interrupt();
			_log.error("Requisição interrompida durante o delay do ResourceCommand /cadastro/salvar [hash=" + requestHash + "]", interruptedException);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, buildErrorResponse("Processamento interrompido no servidor.", null, requestHash));
			
		} catch (Exception exception) {
			
			_log.error("Erro ao processar requisição do ResourceCommand /cadastro/salvar [hash=" + requestHash + "]", exception);
			writeJsonResponse(resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, buildErrorResponse("Erro interno ao processar o cadastro no servidor.", null, requestHash));
			
		}
		
	}

	private JSONObject buildErrorResponse(String message, JSONObject errorsJSON, String requestHash) {

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("success", false);
		jsonObject.put("message", message);
		jsonObject.put("hash", requestHash);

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

	protected long getDelayMs() {
		return _SIMULATED_DELAY_MS;
	}

}