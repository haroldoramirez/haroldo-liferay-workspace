package relatorio.sorteio.instantaneo.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.WebKeys;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.testutil.InMemoryJSONFactory;

class ConsultarRelatorioSorteioMVCResourceCommandTest {

	private ConsultarRelatorioSorteioMVCResourceCommand command;
	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		command = new ConsultarRelatorioSorteioMVCResourceCommand() {

			@Override
			protected long getDelayMs() {
				return 0L;
			}

		};

		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.isGuestUser()).thenReturn(false);
		when(resourceRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);

		when(resourceResponse.getWriter()).thenReturn(
			new PrintWriter(responseBody));
	}

	@Test
	void deveRetornar401QuandoUsuarioNaoEstiverAutenticado() throws Exception {
		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		when(themeDisplay.isSignedIn()).thenReturn(false);
		when(resourceRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "401");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("autenticado"));
	}

	@Test
	void deveProcessarConsultaValidaComStatus200() throws Exception {
		String jsonPayload =
			"{\"codigoCampanha\":\"  2026001  \"," +
			"\"dataInicio\":\"2026-01-01\"," +
			"\"dataFim\":\"2026-01-31\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		assertFalse(result.has("hash"));

		JSONObject dados = result.getJSONObject("dados");
		assertNotNull(dados);
		assertEquals("2026001", dados.getString("codigoCampanha"));
		assertEquals("2026-01-01", dados.getString("dataInicio"));
		assertEquals("2026-01-31", dados.getString("dataFim"));
		assertFalse(dados.has("hash"));

		JSONObject campanha = result.getJSONObject("campanha");
		assertNotNull(campanha);
		assertEquals("2026001", campanha.getString("codigo"));
		assertFalse(campanha.getString("nome").isBlank());
		int maxPremios = campanha.getInt("quantidadeMaximaPremios");
		int premiados = campanha.getInt("quantidadePremiados");
		assertTrue(maxPremios >= 50 && maxPremios <= 1000);
		assertTrue(premiados >= 0 && premiados <= maxPremios);
	}

	@Test
	void deveRetornar400QuandoCamposForemInvalidos() throws Exception {
		String jsonPayload =
			"{\"codigoCampanha\":\"\"," +
			"\"dataInicio\":\"2026-05-20\"," +
			"\"dataFim\":\"2026-05-10\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertFalse(result.has("hash"));

		JSONObject errors = result.getJSONObject("errors");
		assertNotNull(errors);
		assertTrue(errors.has("codigoCampanha"));
		assertTrue(errors.has("dataFim"));
	}

	@Test
	void deveRetornar500QuandoJsonForMalformado() throws Exception {
		String jsonInvalido = "{nao-e-json";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonInvalido.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertFalse(result.has("hash"));
	}

}
