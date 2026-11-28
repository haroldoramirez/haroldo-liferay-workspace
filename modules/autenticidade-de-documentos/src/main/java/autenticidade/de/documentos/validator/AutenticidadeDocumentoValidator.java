package autenticidade.de.documentos.validator;

import autenticidade.de.documentos.dto.IdentificadorArquivoDTO;

import com.liferay.portal.kernel.util.Validator;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validações de regras de negócio no backend para os serviços do módulo
 * Autenticidade de Documentos.
 */
public class AutenticidadeDocumentoValidator {

	public static final long MAX_PDF_SIZE_BYTES = 10L * 1024L * 1024L;
	private static final Pattern _CODIGO_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");
	private static final Set<String> _ALLOWED_CONTENT_TYPES = Set.of("application/pdf", "application/x-pdf", "application/octet-stream");
	private static final byte[] _PDF_MAGIC_HEADER = "%PDF-".getBytes(StandardCharsets.US_ASCII);

	private AutenticidadeDocumentoValidator() {
	}

	public static Map<String, String> validatePdf(String nomeArquivo, String contentType, byte[] conteudo) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (Validator.isBlank(nomeArquivo) || (conteudo == null) || (conteudo.length == 0)) {

			errors.put("arquivo", "Selecione um arquivo PDF para validação.");
			return errors;
		}

		if (conteudo.length > MAX_PDF_SIZE_BYTES) {
			errors.put("arquivo", "O arquivo PDF excede o tamanho máximo permitido de 10 MB.");
			return errors;
		}

		String nomeNormalizado = nomeArquivo.trim().toLowerCase(Locale.ROOT);
		if (!nomeNormalizado.endsWith(".pdf")) {
			errors.put("arquivo", "Formato inválido. Apenas arquivos no formato PDF (.pdf) são aceitos.");
			return errors;
		}

		if (Validator.isNotNull(contentType)) {
			String mime = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
			if (!mime.isEmpty() && !_ALLOWED_CONTENT_TYPES.contains(mime)) {
				errors.put("arquivo", "Tipo de arquivo inválido. Apenas documentos PDF são aceitos.");
				return errors;
			}
		}

		if (!hasPdfMagicHeader(conteudo)) {
			errors.put("arquivo", "O conteúdo do arquivo não corresponde a um documento PDF válido.");
		}

		return errors;
	}

	public static Map<String, String> validateIdentificador(IdentificadorArquivoDTO dto) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (dto == null) {
			errors.put("payload", "Dados do identificador não informados.");
			return errors;
		}

		validateCodigo(dto.getCodigoVerificador(), "codigoVerificador", "Código Verificador", errors);
		validateCodigo(dto.getCodigoCrc(), "codigoCrc", "Código CRC", errors);

		return errors;
		
	}

	private static void validateCodigo(String valor, String campo, String rotulo, Map<String, String> errors) {

		if (Validator.isBlank(valor)) {
			errors.put(campo, rotulo + " é obrigatório.");
			return;
		}

		String trimmed = valor.trim();
		
		if (trimmed.length() < 3) {
			errors.put(campo, rotulo + " deve possuir ao menos 3 caracteres.");
		} else if (trimmed.length() > 64) {
			errors.put(campo, rotulo + " deve possuir no máximo 64 caracteres.");
		} else if (!_CODIGO_PATTERN.matcher(trimmed).matches()) {
			errors.put(campo, rotulo + " deve conter apenas letras, números, ponto, hífen ou sublinhado.");
		}
		
	}

	private static boolean hasPdfMagicHeader(byte[] conteudo) {
		
		if (conteudo.length < _PDF_MAGIC_HEADER.length) {
			return false;
		}

		for (int i = 0; i < _PDF_MAGIC_HEADER.length; i++) {
			if (conteudo[i] != _PDF_MAGIC_HEADER[i]) {
				return false;
			}
		}

		return true;
		
	}

}