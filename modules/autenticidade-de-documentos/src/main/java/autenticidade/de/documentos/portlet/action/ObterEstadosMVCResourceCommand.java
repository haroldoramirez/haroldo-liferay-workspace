package autenticidade.de.documentos.portlet.action;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;
import autenticidade.de.documentos.dto.EstadoDTO;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Validator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;

/**
 * ResourceCommand exclusivo para consultar na internet (API oficial do IBGE)
 * a lista de estados brasileiros e retornar o resultado em JSON ao front-end Angular.
 */
@Component(
	immediate = true,
	property = {
		"javax.portlet.name=" + AutenticidadeDeDocumentosPortletKeys.AutenticidadeDeDocumentosPortlet,
		"mvc.command.name=" + AutenticidadeDeDocumentosPortletKeys.RESOURCE_OBTER_ESTADOS
	},
	service = MVCResourceCommand.class
)
public class ObterEstadosMVCResourceCommand extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		HttpURLConnection connection = null;

		try {
			long delayMs = getDelayMs();
			if (delayMs > 0) {
				Thread.sleep(delayMs);
			}

			connection = openConnection(getIbgeEstadosUrl());

			connection.setRequestMethod("GET");
			connection.setConnectTimeout(_CONNECT_TIMEOUT_MS);
			connection.setReadTimeout(_READ_TIMEOUT_MS);
			connection.setRequestProperty("Accept", ContentTypes.APPLICATION_JSON);
			connection.setRequestProperty(
				"User-Agent", "Autenticidade-De-Documentos-Portlet/1.3.0");

			int statusCode = connection.getResponseCode();

			if (statusCode != HttpServletResponse.SC_OK) {
				String errorMessage =
					"Falha ao consultar a API de estados do IBGE (HTTP " +
						statusCode + ").";

				_log.error(errorMessage);

				writeJsonResponse(
					resourceResponse, HttpServletResponse.SC_BAD_GATEWAY,
					buildErrorResponse(errorMessage));

				return;
			}

			String body = readStream(connection.getInputStream());

			if (Validator.isBlank(body)) {
				writeJsonResponse(
					resourceResponse, HttpServletResponse.SC_BAD_GATEWAY,
					buildErrorResponse(
						"A API de estados retornou uma resposta vazia."));

				return;
			}

			JSONArray ibgeEstadosArray = JSONFactoryUtil.createJSONArray(body);
			JSONArray estadosResponseArray = JSONFactoryUtil.createJSONArray();

			for (int i = 0; i < ibgeEstadosArray.length(); i++) {
				JSONObject item = ibgeEstadosArray.getJSONObject(i);
				EstadoDTO estadoDTO = EstadoDTO.fromIbgeJSONObject(item);

				if (Validator.isNotNull(estadoDTO.getSigla()) &&
					Validator.isNotNull(estadoDTO.getNome())) {

					estadosResponseArray.put(estadoDTO.toJSONObject());
				}
			}

			if (estadosResponseArray.length() == 0) {
				writeJsonResponse(
					resourceResponse, HttpServletResponse.SC_BAD_GATEWAY,
					buildErrorResponse(
						"Nenhum estado brasileiro foi retornado pelo serviço externo."));

				return;
			}

			JSONObject responseJSON = JSONFactoryUtil.createJSONObject();

			responseJSON.put("success", true);
			responseJSON.put("message", "Estados carregados com sucesso.");
			responseJSON.put("estados", estadosResponseArray);

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_OK, responseJSON);
		}
		catch (InterruptedException interruptedException) {
			Thread.currentThread().interrupt();

			_log.error(
				"Requisição interrompida durante o delay do ResourceCommand /cadastro/estados",
				interruptedException);

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
				buildErrorResponse(
					"Carregamento dos estados interrompido no servidor."));
		}
		catch (Exception exception) {
			_log.error(
				"Erro ao obter a lista de estados brasileiros na API externa do IBGE",
				exception);

			String detail = Validator.isNotNull(exception.getMessage())
				? " (" + exception.getMessage() + ")"
				: "";

			writeJsonResponse(
				resourceResponse, HttpServletResponse.SC_BAD_GATEWAY,
				buildErrorResponse(
					"Não foi possível obter a lista de estados brasileiros no serviço externo" +
						detail + "."));
		}
		finally {
			if (connection != null) {
				connection.disconnect();
			}
		}
	}

	private JSONObject buildErrorResponse(String message) {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("success", false);
		jsonObject.put("message", message);

		return jsonObject;
	}

	private String readStream(InputStream inputStream) throws IOException {
		StringBuilder sb = new StringBuilder();

		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line);
			}
		}

		return sb.toString();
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

	protected long getDelayMs() {
		return _SIMULATED_DELAY_MS;
	}

	protected String getIbgeEstadosUrl() {
		return _IBGE_ESTADOS_URL;
	}

	protected HttpURLConnection openConnection(String url) throws IOException {
		return (HttpURLConnection)URI.create(url).toURL().openConnection();
	}

	private static final int _CONNECT_TIMEOUT_MS = 10000;

	private static final String _IBGE_ESTADOS_URL =
		"https://servicodados.ibge.gov.br/api/v1/localidades/estados?orderBy=nome";

	private static final int _READ_TIMEOUT_MS = 10000;

	private static final long _SIMULATED_DELAY_MS = 1500L;

	private static final Log _log = LogFactoryUtil.getLog(
		ObterEstadosMVCResourceCommand.class);

}