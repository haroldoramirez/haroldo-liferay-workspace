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

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ValidarDocumentoMVCResourceCommandTest {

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
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		turnstileVerifier = mock(TurnstileVerifier.class);
		responseBody = new StringWriter();

		when(resourceResponse.getNamespace()).thenReturn(
			"_autenticidadededocumentos_");
		when(resourceResponse.getWriter()).thenReturn(
			new PrintWriter(responseBody));
		when(turnstileVerifier.verify(any(), any())).thenReturn(
			TurnstileVerificationResult.success());
	}

	@Test
	void deveValidarDocumentoPdfECaptchaComStatus200() throws Exception {
		byte[] pdfBytes = "%PDF-1.7\nConteudo de teste\n%%EOF".getBytes(
			StandardCharsets.US_ASCII);

		ValidarDocumentoMVCResourceCommand command = createCommand(
			new ValidarDocumentoMVCResourceCommand.UploadedDocument(
				"certidao.pdf", "application/pdf", pdfBytes, "token-valido"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(turnstileVerifier).verify(eq("token-valido"), any());
		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		JSONObject dados = result.getJSONObject("dados");
		assertNotNull(dados);
		assertEquals("certidao.pdf", dados.getString("nomeArquivo"));
		assertEquals("application/pdf", dados.getString("tipoConteudo"));
		assertEquals(pdfBytes.length, dados.getLong("tamanhoBytes"));
		assertEquals(64, dados.getString("hashSha256").length());
	}

	@Test
	void deveRetornar400QuandoTokenCaptchaEstiverAusente() throws Exception {
		byte[] pdfBytes = "%PDF-1.7\nConteudo de teste\n%%EOF".getBytes(
			StandardCharsets.US_ASCII);

		ValidarDocumentoMVCResourceCommand command = createCommand(
			new ValidarDocumentoMVCResourceCommand.UploadedDocument(
				"certidao.pdf", "application/pdf", pdfBytes, ""));

		command.doServeResource(resourceRequest, resourceResponse);

		verifyNoInteractions(turnstileVerifier);
		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getJSONObject("errors").has("turnstileToken"));
	}

	@Test
	void deveRetornar400QuandoCaptchaForRejeitadoPelaCloudflare()
		throws Exception {

		when(turnstileVerifier.verify(eq("token-invalido"), any())).thenReturn(
			TurnstileVerificationResult.failure(
				"Falha na validação do CAPTCHA.",
				Collections.singletonList("invalid-input-response")));

		byte[] pdfBytes = "%PDF-1.7\nConteudo de teste\n%%EOF".getBytes(
			StandardCharsets.US_ASCII);

		ValidarDocumentoMVCResourceCommand command = createCommand(
			new ValidarDocumentoMVCResourceCommand.UploadedDocument(
				"certidao.pdf", "application/pdf", pdfBytes, "token-invalido"));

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
	void deveRetornar400QuandoNenhumArquivoForEnviado() throws Exception {
		ValidarDocumentoMVCResourceCommand command = createCommand(null);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
	}

	@Test
	void deveRetornar400QuandoArquivoNaoForPdf() throws Exception {
		byte[] txtBytes = "conteudo texto simples".getBytes(
			StandardCharsets.UTF_8);

		ValidarDocumentoMVCResourceCommand command = createCommand(
			new ValidarDocumentoMVCResourceCommand.UploadedDocument(
				"arquivo.txt", "text/plain", txtBytes, "token-valido"));

		command.doServeResource(resourceRequest, resourceResponse);

		verifyNoInteractions(turnstileVerifier);
		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "400");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		JSONObject errors = result.getJSONObject("errors");
		assertNotNull(errors);
		assertTrue(errors.has("arquivo"));
	}

	@Test
	void deveRetornar500QuandoOcorrerErroDeLeitura() throws Exception {
		ValidarDocumentoMVCResourceCommand command =
			new ValidarDocumentoMVCResourceCommand() {
				@Override
				protected long getDelayMs() {
					return 0L;
				}

				@Override
				protected TurnstileVerifier getTurnstileVerifier() {
					return turnstileVerifier;
				}

				@Override
				protected UploadedDocument readUploadedDocument(
						ResourceRequest request, String namespace)
					throws IOException {

					throw new IOException("Erro de leitura simulado");
				}
			};

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
	}

	private ValidarDocumentoMVCResourceCommand createCommand(
		ValidarDocumentoMVCResourceCommand.UploadedDocument doc) {

		return new ValidarDocumentoMVCResourceCommand() {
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

			@Override
			protected UploadedDocument readUploadedDocument(
				ResourceRequest request, String namespace) {

				return doc;
			}
		};
	}

}