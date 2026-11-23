package angular.liferay.start.portlet.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import angular.liferay.start.portlet.dto.CadastroDTO;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CadastroValidatorTest {

	@Test
	void deveValidarCadastroCompletoComCpfValido() {
		CadastroDTO dto = new CadastroDTO(
			"João da Silva", "11987654321", "52998224725", "1992-08-20", "SP");

		Map<String, String> errors = CadastroValidator.validate(dto);

		assertTrue(errors.isEmpty(), "Não deveria haver erros: " + errors);
	}

	@Test
	void deveValidarCadastroCompletoComCnpjETelefoneFixoValidos() {
		CadastroDTO dto = new CadastroDTO(
			"Empresa Tecnologia Ltda", "(31) 3344-5566", "11.222.333/0001-81",
			"2005-03-10", "mg");

		Map<String, String> errors = CadastroValidator.validate(dto);

		assertTrue(errors.isEmpty(), "Não deveria haver erros: " + errors);
	}

	@Test
	void deveRetornarErroQuandoDtoForNulo() {
		Map<String, String> errors = CadastroValidator.validate(null);

		assertTrue(errors.containsKey("payload"));
	}

	@Test
	void deveRejeitarCamposObrigatoriosVazios() {
		CadastroDTO dto = new CadastroDTO("", "", "", "", "");

		Map<String, String> errors = CadastroValidator.validate(dto);

		assertTrue(errors.containsKey("nomeRazaoSocial"));
		assertTrue(errors.containsKey("telefone"));
		assertTrue(errors.containsKey("cpfCnpj"));
		assertTrue(errors.containsKey("dataNascimento"));
		assertTrue(errors.containsKey("estado"));
	}

	@Test
	void deveRejeitarNomeCurtoOuMuitoLongo() {
		CadastroDTO curto = new CadastroDTO(
			"AB", "11987654321", "52998224725", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(curto).containsKey("nomeRazaoSocial"));

		CadastroDTO longo = new CadastroDTO(
			"A".repeat(151), "11987654321", "52998224725", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(longo).containsKey("nomeRazaoSocial"));
	}

	@Test
	void deveRejeitarTelefonesInvalidos() {
		CadastroDTO semNove = new CadastroDTO(
			"Maria Silva", "11887654321", "52998224725", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(semNove).containsKey("telefone"));

		CadastroDTO dddInvalido = new CadastroDTO(
			"Maria Silva", "05987654321", "52998224725", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(dddInvalido).containsKey("telefone"));

		CadastroDTO repetido = new CadastroDTO(
			"Maria Silva", "11111111111", "52998224725", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(repetido).containsKey("telefone"));
	}

	@Test
	void deveRejeitarCpfECnpjInvalidos() {
		CadastroDTO cpfInvalido = new CadastroDTO(
			"Maria Silva", "11987654321", "52998224720", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(cpfInvalido).containsKey("cpfCnpj"));

		CadastroDTO cpfRepetido = new CadastroDTO(
			"Maria Silva", "11987654321", "11111111111", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(cpfRepetido).containsKey("cpfCnpj"));

		CadastroDTO cnpjInvalido = new CadastroDTO(
			"Empresa Ltda", "11987654321", "11222333000180", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(cnpjInvalido).containsKey("cpfCnpj"));

		CadastroDTO incompleto = new CadastroDTO(
			"Maria Silva", "11987654321", "123456", "1990-01-01", "SP");
		assertTrue(CadastroValidator.validate(incompleto).containsKey("cpfCnpj"));
	}

	@Test
	void deveRejeitarDatasDeNascimentoInvalidas() {
		CadastroDTO futura = new CadastroDTO(
			"Maria Silva", "11987654321", "52998224725",
			LocalDate.now().plusDays(1).toString(), "SP");
		assertTrue(CadastroValidator.validate(futura).containsKey("dataNascimento"));

		CadastroDTO antiga = new CadastroDTO(
			"Maria Silva", "11987654321", "52998224725", "1899-12-31", "SP");
		assertTrue(CadastroValidator.validate(antiga).containsKey("dataNascimento"));

		CadastroDTO formatoErrado = new CadastroDTO(
			"Maria Silva", "11987654321", "52998224725", "20/08/1992", "SP");
		assertTrue(
			CadastroValidator.validate(formatoErrado).containsKey("dataNascimento"));
	}

	@Test
	void deveRejeitarEstadoInvalido() {
		CadastroDTO ufInvalida = new CadastroDTO(
			"Maria Silva", "11987654321", "52998224725", "1990-01-01", "XX");

		Map<String, String> errors = CadastroValidator.validate(ufInvalida);

		assertTrue(errors.containsKey("estado"));
		assertFalse(errors.containsKey("nomeRazaoSocial"));
	}

}
