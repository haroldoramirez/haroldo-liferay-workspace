package autenticidade.de.documentos.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import autenticidade.de.documentos.dto.IdentificadorArquivoDTO;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AutenticidadeDocumentoValidatorTest {

	private static final byte[] PDF_VALIDO =
		"%PDF-1.7\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(
			StandardCharsets.US_ASCII);

	@Test
	void deveValidarPdfValido() {
		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validatePdf(
				"documento.pdf", "application/pdf", PDF_VALIDO);

		assertTrue(errors.isEmpty(), "Não deveria haver erros: " + errors);
	}

	@Test
	void deveRejeitarArquivoVazioOuNulo() {
		assertTrue(
			AutenticidadeDocumentoValidator.validatePdf(
				null, "application/pdf", null).containsKey("arquivo"));

		assertTrue(
			AutenticidadeDocumentoValidator.validatePdf(
				"documento.pdf", "application/pdf", new byte[0]).containsKey(
					"arquivo"));
	}

	@Test
	void deveRejeitarExtensaoDiferenteDePdf() {
		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validatePdf(
				"documento.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				PDF_VALIDO);

		assertTrue(errors.containsKey("arquivo"));
	}

	@Test
	void deveRejeitarTipoMimeInvalido() {
		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validatePdf(
				"documento.pdf", "text/plain", PDF_VALIDO);

		assertTrue(errors.containsKey("arquivo"));
	}

	@Test
	void deveRejeitarArquivoSemAssinaturaBinariaPdf() {
		byte[] conteudoInvalido = "nao e um pdf".getBytes(
			StandardCharsets.UTF_8);

		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validatePdf(
				"falso.pdf", "application/pdf", conteudoInvalido);

		assertTrue(errors.containsKey("arquivo"));
	}

	@Test
	void deveValidarIdentificadorCompleto() {
		IdentificadorArquivoDTO dto = new IdentificadorArquivoDTO(
			"01234567", "8A9B0C1D");

		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validateIdentificador(dto);

		assertTrue(errors.isEmpty(), "Não deveria haver erros: " + errors);
	}

	@Test
	void deveRetornarErroQuandoIdentificadorForNulo() {
		Map<String, String> errors =
			AutenticidadeDocumentoValidator.validateIdentificador(null);

		assertTrue(errors.containsKey("payload"));
	}

	@Test
	void deveRejeitarCodigosObrigatoriosVaziosOuInvalidos() {
		IdentificadorArquivoDTO vazio = new IdentificadorArquivoDTO("", "");
		Map<String, String> errosVazio =
			AutenticidadeDocumentoValidator.validateIdentificador(vazio);
		assertTrue(errosVazio.containsKey("codigoVerificador"));
		assertTrue(errosVazio.containsKey("codigoCrc"));

		IdentificadorArquivoDTO curto = new IdentificadorArquivoDTO(
			"AB", "8A9B0C1D");
		Map<String, String> errosCurto =
			AutenticidadeDocumentoValidator.validateIdentificador(curto);
		assertTrue(errosCurto.containsKey("codigoVerificador"));
		assertFalse(errosCurto.containsKey("codigoCrc"));

		IdentificadorArquivoDTO caracteresInvalidos =
			new IdentificadorArquivoDTO("01234567", "CRC INVALIDO!");
		Map<String, String> errosChar =
			AutenticidadeDocumentoValidator.validateIdentificador(
				caracteresInvalidos);
		assertFalse(errosChar.containsKey("codigoVerificador"));
		assertTrue(errosChar.containsKey("codigoCrc"));
	}

}