package autenticidade.de.documentos.service;

import java.util.Collections;
import java.util.List;

/**
 * Resultado da validação do token Cloudflare Turnstile no backend.
 */
public final class TurnstileVerificationResult {

	private final boolean _valid;
	private final String _errorMessage;
	private final List<String> _errorCodes;

	private TurnstileVerificationResult(boolean valid, String errorMessage, List<String> errorCodes) {

		_valid = valid;
		_errorMessage = errorMessage;
		_errorCodes = errorCodes != null ? Collections.unmodifiableList(errorCodes) : Collections.emptyList();
		
	}

	public static TurnstileVerificationResult success() {
		return new TurnstileVerificationResult(true, null, Collections.emptyList());
	}

	public static TurnstileVerificationResult failure(String errorMessage, List<String> errorCodes) {
		return new TurnstileVerificationResult(false, errorMessage, errorCodes);	
	}

	public boolean isValid() {
		return _valid;
	}

	public String getErrorMessage() {
		return _errorMessage;
	}

	public List<String> getErrorCodes() {
		return _errorCodes;
	}

}