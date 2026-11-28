package autenticidade.de.documentos.service;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.servlet.http.HttpServletResponse;

/**
 * Serviço responsável por resolver as chaves do Cloudflare Turnstile (com
 * fallback para as chaves oficiais de teste da Cloudflare) e validar o token
 * recebido do front-end no endpoint oficial siteverify.
 */
public class TurnstileVerifier {
	
	private static final Log _log = LogFactoryUtil.getLog(TurnstileVerifier.class);
	
	private static final int _CONNECT_TIMEOUT_MS = 10000;
	private static final int _READ_TIMEOUT_MS = 10000;
	private static final String _SITEVERIFY_URL = resolveSiteUrlVerify();

	public static String resolveSiteKey() {
		return resolveConfigValue(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_SITE_KEY_PROPERTY, "TURNSTILE_SITE_KEY", AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SITE_KEY);
	}
	
	public static String resolveSiteUrlVerify() {
		return resolveConfigValue(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_SITE_URL_VERIFY_PROPERTY, "TURNSTILE_SITE_URL_VERIFY", AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SITE_URL_VERIFY);
	}

	public static String resolveSecretKey() {
		return resolveConfigValue(AutenticidadeDeDocumentosPortletKeys.TURNSTILE_SECRET_KEY_PROPERTY, "TURNSTILE_SECRET_KEY", AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SECRET_KEY);
	}

	public TurnstileVerificationResult verify(String token, String remoteIp) {
		
		if (Validator.isBlank(token)) {
			
			return TurnstileVerificationResult.failure(
				"Confirme a verificação de segurança (CAPTCHA) antes de consultar.",
				Collections.singletonList("missing-input-response"));
			
		}

		HttpURLConnection connection = null;

		try {
			
			connection = openConnection(getSiteVerifyUrl());
			
			connection.setRequestMethod("POST");
			connection.setConnectTimeout(_CONNECT_TIMEOUT_MS);
			connection.setReadTimeout(_READ_TIMEOUT_MS);
			connection.setDoOutput(true);
			connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
			connection.setRequestProperty("Accept", ContentTypes.APPLICATION_JSON);

			StringBuilder formBody = new StringBuilder();
			
			formBody.append("secret=");
			formBody.append(URLEncoder.encode(getSecretKey(), StandardCharsets.UTF_8));
			formBody.append("&response=");
			formBody.append(URLEncoder.encode(token.trim(), StandardCharsets.UTF_8));

			if (Validator.isNotNull(remoteIp)) {
				formBody.append("&remoteip=");
				formBody.append(URLEncoder.encode(remoteIp.trim(), StandardCharsets.UTF_8));
			}

			byte[] payloadBytes = formBody.toString().getBytes(StandardCharsets.UTF_8);

			try (OutputStream outputStream = connection.getOutputStream()) {
				outputStream.write(payloadBytes);
				outputStream.flush();
			}

			int statusCode = connection.getResponseCode();

			if (statusCode != HttpServletResponse.SC_OK) {
				_log.error("Falha ao validar CAPTCHA Cloudflare Turnstile (HTTP " + statusCode + ").");

				return TurnstileVerificationResult.failure(
					"Não foi possível validar o CAPTCHA no serviço da Cloudflare (HTTP " + statusCode + ").",
					Collections.singletonList("siteverify-http-" + statusCode));
			}

			String responseBody = readStream(connection.getInputStream());

			if (Validator.isBlank(responseBody)) {
				return TurnstileVerificationResult.failure("Resposta vazia do serviço de validação do CAPTCHA.",
						Collections.singletonList("empty-response"));
			}

			JSONObject jsonResponse = JSONFactoryUtil.createJSONObject(responseBody);

			if (jsonResponse.getBoolean("success")) {
				return TurnstileVerificationResult.success();
			}

			List<String> errorCodes = extractErrorCodes(jsonResponse.getJSONArray("error-codes"));

			String message = errorCodes.contains("timeout-or-duplicate")
					? "A verificação de segurança (CAPTCHA) expirou ou já foi utilizada. Refaça o CAPTCHA."
					: "Falha na validação do CAPTCHA. Refaça a verificação de segurança e tente novamente.";

			return TurnstileVerificationResult.failure(message, errorCodes);
			
		} catch (Exception exception) {
			
			_log.error("Erro ao comunicar com o serviço siteverify do Cloudflare Turnstile", exception);

			return TurnstileVerificationResult.failure(
					"Não foi possível validar o CAPTCHA no serviço da Cloudflare. Tente novamente.",
					Collections.singletonList("verification-error"));
			
		} finally {
			if (connection != null) {
				connection.disconnect();
			}
		}
	}

	protected String getSecretKey() {
		return resolveSecretKey();
	}

	protected String getSiteVerifyUrl() {
		return _SITEVERIFY_URL;
	}

	protected HttpURLConnection openConnection(String url) throws IOException {
		return (HttpURLConnection) URI.create(url).toURL().openConnection();
	}

	private static String resolveConfigValue(String propertyName, String envName, String defaultValue) {

		String systemProp = System.getProperty(propertyName);
		
		if (Validator.isNotNull(systemProp)) {
			return systemProp.trim();
		}

		String envValue = System.getenv(envName);
		
		if (Validator.isNotNull(envValue)) {
			return envValue.trim();
		}

		try {
			
			String portalProp = PropsUtil.get(propertyName);
			
			if (Validator.isNotNull(portalProp)) {
				return portalProp.trim();
			}
			
		} catch (Throwable ignored) {
			// Em testes unitários fora do container OSGi, PropsUtil pode não estar
			// inicializado.
		}

		return defaultValue;
		
	}

	private List<String> extractErrorCodes(JSONArray errorCodesArray) {
		
		if (errorCodesArray == null) {
			return Collections.emptyList();
		}

		List<String> codes = new ArrayList<>();
		
		for (int i = 0; i < errorCodesArray.length(); i++) {
			
			String code = errorCodesArray.getString(i);
			
			if (Validator.isNotNull(code)) {
				codes.add(code);
			}
			
		}

		return codes;
		
	}

	private String readStream(InputStream inputStream) throws IOException {
		
		StringBuilder sb = new StringBuilder();

		try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

			String line;
			
			while ((line = reader.readLine()) != null) {
				sb.append(line);
			}
			
		}

		return sb.toString();
		
	}

}