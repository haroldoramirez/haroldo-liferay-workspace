package autenticidade.de.documentos.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import autenticidade.de.documentos.service.TurnstileVerificationResult;
import autenticidade.de.documentos.service.TurnstileVerifier;
import autenticidade.de.documentos.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsultarIdentificadorMVCResourceCommandTest {

	private ConsultarIdentificadorMVCResourceCommand command;
	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private TurnstileVerifier turnstileVerifier;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		turnstileVerifier = mock(TurnstileVerifier.class);
		when(turnstileVerifier.verify(any(), any())).thenReturn(
			TurnstileVerificationResult.success());

		command = new ConsultarIdentificadorMVCResourceCommand() {
			@Override
			protected long getDelayMs() {
				return 0L;
			}

			@Override
			protected TurnstileVerifier getTurnstileVerifier() {
				return turnstileVerifier;
			}

			@Override
			protected String resolveRemoteIp(ResourceRequest request) {
				return "127.0.0.1";
			}
		};

		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(
			new PrintWriter(responseBody));
	}

	@Test
	void deveConsultarIdentificadorECaptchaValidosComStatus200()
		throws Exception {

		String jsonPayload =
			"{\"codigoVerificador\":\"01234567\"," +
			"\"codigoCrc\":\"8A9B0C1D\"," +
			"\"turnstileToken\":\"token-valido\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(turnstileVerifier).verify(eq("token-valido"), eq("127.0.0.1"));
		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		JSONObject dados = result.getJSONObject("dados");
		assertNotNull(dados);
		assertEquals("01234567", dados.getString("codigoVerificador"));
		assertEquals("8A9B0C1D", dados.getString("codigoCrc"));
	}

	@Test
	void deveRetornar400QuandoCamposOuCaptchaForemInvalidos() throws Exception {
		String jsonPayload =
			"{\"codigoVerificador\":\"AB\",\"codigoCrc\":\"\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verifyNoInteractions(turnstileVerifier);
		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		JSONObject errors = result.getJSONObject("errors");
		assertNotNull(errors);
		assertTrue(errors.has("codigoVerificador"));
		assertTrue(errors.has("codigoCrc"));
		assertTrue(errors.has("turnstileToken"));
	}

	@Test
	void deveRetornar400QuandoCaptchaForRejeitadoPelaCloudflare()
		throws Exception {

		when(turnstileVerifier.verify(eq("token-rejeitado"), any())).thenReturn(
			TurnstileVerificationResult.failure(
				"Falha na validação do CAPTCHA.",
				Collections.singletonList("invalid-input-response")));

		String jsonPayload =
			"{\"codigoVerificador\":\"01234567\"," +
			"\"codigoCrc\":\"8A9B0C1D\"," +
			"\"turnstileToken\":\"token-rejeitado\"}";

		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream(
				jsonPayload.getBytes(StandardCharsets.UTF_8)));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("CAPTCHA"));
		assertTrue(result.getJSONObject("errors").has("turnstileToken"));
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
	}

}