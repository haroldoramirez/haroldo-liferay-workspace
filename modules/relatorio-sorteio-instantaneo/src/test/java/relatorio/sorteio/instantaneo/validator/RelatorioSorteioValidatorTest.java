package relatorio.sorteio.instantaneo.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.dto.RelatorioSorteioConsultaDTO;

class RelatorioSorteioValidatorTest {

	@Test
	void deveAceitarConsultaValidaComCodigoNumerico() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"2026001", "2026-01-01", "2026-01-31");

		Map<String, String> errors = RelatorioSorteioValidator.validate(dto);

		assertTrue(errors.isEmpty());
	}

	@Test
	void deveAceitarMesmaDataParaInicioEFim() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"12345", "2026-05-10", "2026-05-10");

		Map<String, String> errors = RelatorioSorteioValidator.validate(dto);

		assertTrue(errors.isEmpty());
	}

	@Test
	void deveRejeitarDtoNulo() {
		Map<String, String> errors = RelatorioSorteioValidator.validate(null);

		assertTrue(errors.containsKey("payload"));
	}

	@Test
	void deveRejeitarCamposObrigatoriosVazios() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"  ", "", null);

		Map<String, String> errors = RelatorioSorteioValidator.validate(dto);

		assertTrue(errors.containsKey("codigoCampanha"));
		assertTrue(errors.containsKey("dataInicio"));
		assertTrue(errors.containsKey("dataFim"));
	}

	@Test
	void deveRejeitarCodigoCampanhaComLetrasSimbolosOuMuitoLongo() {
		RelatorioSorteioConsultaDTO comLetras = new RelatorioSorteioConsultaDTO(
			"CAMP2026", "2026-01-01", "2026-01-10");

		Map<String, String> errorsLetras = RelatorioSorteioValidator.validate(
			comLetras);

		assertTrue(errorsLetras.containsKey("codigoCampanha"));

		RelatorioSorteioConsultaDTO comSimbolos =
			new RelatorioSorteioConsultaDTO(
				"2026-01", "2026-01-01", "2026-01-10");

		Map<String, String> errorsSimbolos = RelatorioSorteioValidator.validate(
			comSimbolos);

		assertTrue(errorsSimbolos.containsKey("codigoCampanha"));

		RelatorioSorteioConsultaDTO tooLong = new RelatorioSorteioConsultaDTO(
			"1".repeat(51), "2026-01-01", "2026-01-10");

		Map<String, String> errorsLength = RelatorioSorteioValidator.validate(
			tooLong);

		assertTrue(errorsLength.containsKey("codigoCampanha"));
	}

	@Test
	void deveRejeitarDatasComFormatoInvalido() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"2026001", "01/01/2026", "31-01-2026");

		Map<String, String> errors = RelatorioSorteioValidator.validate(dto);

		assertFalse(errors.containsKey("codigoCampanha"));
		assertTrue(errors.containsKey("dataInicio"));
		assertTrue(errors.containsKey("dataFim"));
	}

	@Test
	void deveRejeitarDataFimAnteriorADataInicio() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"2026001", "2026-03-15", "2026-03-10");

		Map<String, String> errors = RelatorioSorteioValidator.validate(dto);

		assertFalse(errors.containsKey("dataInicio"));
		assertTrue(errors.containsKey("dataFim"));
	}

}
