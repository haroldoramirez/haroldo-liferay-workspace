package relatorio.sorteio.instantaneo.portlet.action;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.testutil.InMemoryJSONFactory;

class ExportarGanhadoresMVCResourceCommandTest {

	private ExportarGanhadoresMVCResourceCommand command;
	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private ByteArrayOutputStream binaryOutput;
	private StringWriter textOutput;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		command = new ExportarGanhadoresMVCResourceCommand();
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		binaryOutput = new ByteArrayOutputStream();
		textOutput = new StringWriter();

		ThemeDisplay themeDisplay = mock(ThemeDisplay.class);
		User user = mock(User.class);
		when(themeDisplay.isSignedIn()).thenReturn(true);
		when(themeDisplay.getUser()).thenReturn(user);
		when(user.isGuestUser()).thenReturn(false);
		when(resourceRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			themeDisplay);

		when(resourceResponse.getPortletOutputStream()).thenReturn(
			binaryOutput);
		when(resourceResponse.getWriter()).thenReturn(
			new PrintWriter(textOutput));
	}

	@Test
	void deveRetornar401QuandoUsuarioNaoEstiverAutenticado() throws Exception {
		when(resourceRequest.getAttribute(WebKeys.THEME_DISPLAY)).thenReturn(
			null);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "401");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			textOutput.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("autenticado"));
	}

	@Test
	void deveGerarArquivoXlsxComStatus200EHeadersDeDownload() throws Exception {
		String jsonPayload =
			"{\"codigoCampanha\":\"2026001\"," +
			"\"dataInicio\":\"2026-01-01\"," +
			"\"dataFim\":\"2026-01-31\"," +
			"\"quantidadePremiados\":10}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(
			"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		verify(resourceResponse).setProperty(
			"Content-Disposition",
			"attachment; filename=\"ganhadores-campanha-2026001.xlsx\"");

		byte[] bytes = binaryOutput.toByteArray();
		assertTrue(bytes.length > 0);
		assertTrue(bytes[0] == 'P' && bytes[1] == 'K');
	}

	@Test
	void deveRetornar400QuandoParametrosForemInvalidos() throws Exception {
		String jsonPayload =
			"{\"codigoCampanha\":\"ABC\"," +
			"\"dataInicio\":\"2026-02-10\"," +
			"\"dataFim\":\"2026-02-01\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			textOutput.toString());

		assertFalse(result.getBoolean("success"));
	}

	@Test
	void deveRetornar500QuandoJsonForMalformado() throws Exception {
		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				"{invalido".getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			textOutput.toString());

		assertFalse(result.getBoolean("success"));
	}

}
