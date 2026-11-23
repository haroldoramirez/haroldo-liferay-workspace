package angular.liferay.start.portlet.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import angular.liferay.start.portlet.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ObterEstadosMVCResourceCommandTest {

	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
	}

	@Test
	void deveRetornarEstadosQuandoApiExternaResponder200() throws Exception {
		String ibgeBody =
			"[{\"id\":12,\"sigla\":\"AC\",\"nome\":\"Acre\"}," +
			"{\"id\":35,\"sigla\":\"SP\",\"nome\":\"São Paulo\"}]";

		HttpURLConnection connection = mockConnection(200, ibgeBody);
		ObterEstadosMVCResourceCommand command = createCommand(connection);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);
		verify(connection).disconnect();

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		JSONArray estados = result.getJSONArray("estados");
		assertNotNull(estados);
		assertEquals(2, estados.length());
		assertEquals("AC", estados.getJSONObject(0).getString("sigla"));
		assertEquals("Acre", estados.getJSONObject(0).getString("nome"));
		assertEquals("SP", estados.getJSONObject(1).getString("sigla"));
		assertEquals("São Paulo", estados.getJSONObject(1).getString("nome"));
	}

	@Test
	void deveRetornar502QuandoApiExternaResponderErroHttp() throws Exception {
		HttpURLConnection connection = mockConnection(503, "Service Unavailable");
		ObterEstadosMVCResourceCommand command = createCommand(connection);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "502");
		verify(connection).disconnect();

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("503"));
	}

	@Test
	void deveRetornar502QuandoApiExternaRetornarListaVazia() throws Exception {
		HttpURLConnection connection = mockConnection(200, "[]");
		ObterEstadosMVCResourceCommand command = createCommand(connection);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "502");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("Nenhum estado"));
	}

	@Test
	void deveRetornar502QuandoApiExternaRetornarCorpoVazio() throws Exception {
		HttpURLConnection connection = mockConnection(200, "");
		ObterEstadosMVCResourceCommand command = createCommand(connection);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "502");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("resposta vazia"));
	}

	@Test
	void deveRetornar502QuandoOcorrerErroDeConexao() throws Exception {
		ObterEstadosMVCResourceCommand command = new ObterEstadosMVCResourceCommand() {
			@Override
			protected long getDelayMs() {
				return 0L;
			}

			@Override
			protected HttpURLConnection openConnection(String url)
				throws IOException {

				throw new IOException("Timeout ao conectar no IBGE");
			}
		};

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "502");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(
			result.getString("message").contains("Timeout ao conectar no IBGE"));
	}

	private HttpURLConnection mockConnection(int statusCode, String body)
		throws IOException {

		HttpURLConnection connection = mock(HttpURLConnection.class);
		when(connection.getResponseCode()).thenReturn(statusCode);
		when(connection.getInputStream()).thenReturn(
			new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
		return connection;
	}

	private ObterEstadosMVCResourceCommand createCommand(
		HttpURLConnection connection) {

		return new ObterEstadosMVCResourceCommand() {
			@Override
			protected long getDelayMs() {
				return 0L;
			}

			@Override
			protected HttpURLConnection openConnection(String url) {
				return connection;
			}
		};
	}

}
