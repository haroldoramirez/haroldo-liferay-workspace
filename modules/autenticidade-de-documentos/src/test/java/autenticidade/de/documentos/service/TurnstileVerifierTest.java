package autenticidade.de.documentos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;
import autenticidade.de.documentos.testutil.InMemoryJSONFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TurnstileVerifierTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveUsarChavesOficiaisDeTesteComoPadrao() {
		assertEquals(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SITE_KEY, TurnstileVerifier.resolveSiteKey());
		assertEquals(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SITE_URL_VERIFY,
				TurnstileVerifier.resolveSiteUrlVerify());
		assertEquals(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SECRET_KEY,
				TurnstileVerifier.resolveSecretKey());
	}

	@Test
	void deveFalharQuandoTokenEstiverEmBranco() {
		TurnstileVerifier verifier = new TurnstileVerifier();

		TurnstileVerificationResult result = verifier.verify("   ", "127.0.0.1");

		assertFalse(result.isValid());
		assertTrue(result.getErrorCodes().contains("missing-input-response"));
	}

	@Test
	void deveValidarTokenQuandoSiteverifyRetornarSuccessTrue() throws Exception {
		ByteArrayOutputStream sentBody = new ByteArrayOutputStream();
		HttpURLConnection connection = mockConnection(200, "{\"success\":true}", sentBody);

		TurnstileVerifier verifier = createVerifier(connection);

		TurnstileVerificationResult result = verifier.verify("token-valido-teste", "127.0.0.1");

		assertTrue(result.isValid());
		verify(connection).disconnect();

		String payload = sentBody.toString(StandardCharsets.UTF_8);
		assertTrue(payload.contains("secret=" + AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SECRET_KEY));
		assertTrue(payload.contains("response=token-valido-teste"));
		assertTrue(payload.contains("remoteip=127.0.0.1"));
	}

	@Test
	void deveRetornarMensagemEspecificaQuandoTokenEstiverExpiradoOuDuplicado() throws Exception {

		ByteArrayOutputStream sentBody = new ByteArrayOutputStream();
		HttpURLConnection connection = mockConnection(200,
				"{\"success\":false,\"error-codes\":[\"timeout-or-duplicate\"]}", sentBody);

		TurnstileVerifier verifier = createVerifier(connection);

		TurnstileVerificationResult result = verifier.verify("token-expirado", null);

		assertFalse(result.isValid());
		assertTrue(result.getErrorCodes().contains("timeout-or-duplicate"));
		assertTrue(result.getErrorMessage().contains("expirou"));
	}

	@Test
	void deveFalharQuandoSiteverifyRetornarErroHttp() throws Exception {
		ByteArrayOutputStream sentBody = new ByteArrayOutputStream();
		HttpURLConnection connection = mockConnection(503, "Service Unavailable", sentBody);

		TurnstileVerifier verifier = createVerifier(connection);

		TurnstileVerificationResult result = verifier.verify("token", null);

		assertFalse(result.isValid());
		assertTrue(result.getErrorMessage().contains("503"));
	}

	@Test
	void deveFalharQuandoOcorrerErroDeConexao() {
		TurnstileVerifier verifier = new TurnstileVerifier() {
			@Override
			protected HttpURLConnection openConnection(String url) throws IOException {

				throw new IOException("Timeout de rede");
			}
		};

		TurnstileVerificationResult result = verifier.verify("token", null);

		assertFalse(result.isValid());
		assertTrue(result.getErrorCodes().contains("verification-error"));
	}

	private HttpURLConnection mockConnection(int statusCode, String body, ByteArrayOutputStream sentBody) throws IOException {

		HttpURLConnection connection = mock(HttpURLConnection.class);
		when(connection.getOutputStream()).thenReturn(sentBody);
		when(connection.getResponseCode()).thenReturn(statusCode);
		when(connection.getInputStream()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
		return connection;
	}

	private TurnstileVerifier createVerifier(HttpURLConnection connection) {
		return new TurnstileVerifier() {
			@Override
			protected HttpURLConnection openConnection(String url) {
				return connection;
			}
		};
	}

}