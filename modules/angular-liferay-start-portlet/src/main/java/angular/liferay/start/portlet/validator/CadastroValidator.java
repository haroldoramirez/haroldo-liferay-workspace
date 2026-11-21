package angular.liferay.start.portlet.validator;

import angular.liferay.start.portlet.dto.CadastroDTO;

import com.liferay.portal.kernel.util.Validator;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Validação de regras de negócio no backend para os dados recebidos no CadastroDTO.
 */
public class CadastroValidator {

	private static final Set<String> _UFS_VALIDAS = Set.of(
		"AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT",
		"MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO",
		"RR", "SC", "SP", "SE", "TO");

	private CadastroValidator() {
	}

	public static Map<String, String> validate(CadastroDTO dto) {
		Map<String, String> errors = new LinkedHashMap<>();

		if (dto == null) {
			errors.put("payload", "Dados de cadastro não informados.");
			return errors;
		}

		String nome = dto.getNomeRazaoSocial();
		if (Validator.isBlank(nome)) {
			errors.put("nomeRazaoSocial", "Nome / Razão Social é obrigatório.");
		}
		else if (nome.trim().length() < 3) {
			errors.put(
				"nomeRazaoSocial",
				"Nome / Razão Social deve possuir ao menos 3 caracteres.");
		}
		else if (nome.trim().length() > 150) {
			errors.put(
				"nomeRazaoSocial",
				"Nome / Razão Social deve possuir no máximo 150 caracteres.");
		}

		String telefone = dto.getTelefone() != null
			? dto.getTelefone().replaceAll("\\D", "")
			: "";
		if (telefone.isEmpty()) {
			errors.put("telefone", "Telefone é obrigatório.");
		}
		else if (!isTelefoneValido(telefone)) {
			errors.put(
				"telefone",
				"Telefone inválido. Informe DDD + número (10 ou 11 dígitos).");
		}

		String cpfCnpj = dto.getCpfCnpj() != null
			? dto.getCpfCnpj().replaceAll("\\D", "")
			: "";
		if (cpfCnpj.isEmpty()) {
			errors.put("cpfCnpj", "CPF / CNPJ é obrigatório.");
		}
		else if (cpfCnpj.length() == 11) {
			if (!isCpfValido(cpfCnpj)) {
				errors.put("cpfCnpj", "CPF inválido.");
			}
		}
		else if (cpfCnpj.length() == 14) {
			if (!isCnpjValido(cpfCnpj)) {
				errors.put("cpfCnpj", "CNPJ inválido.");
			}
		}
		else {
			errors.put(
				"cpfCnpj",
				"Informe um CPF (11 dígitos) ou CNPJ (14 dígitos).");
		}

		String dataNascimento = dto.getDataNascimento();
		if (Validator.isBlank(dataNascimento)) {
			errors.put("dataNascimento", "Data de Nascimento é obrigatória.");
		}
		else {
			try {
				LocalDate data = LocalDate.parse(dataNascimento.trim());
				if (data.getYear() < 1900) {
					errors.put(
						"dataNascimento",
						"A data de nascimento deve ser igual ou posterior a 1900.");
				}
				else if (data.isAfter(LocalDate.now())) {
					errors.put(
						"dataNascimento",
						"A data de nascimento não pode ser futura.");
				}
			}
			catch (DateTimeParseException dtpe) {
				errors.put(
					"dataNascimento",
					"Data de nascimento inválida. Use o formato YYYY-MM-DD.");
			}
		}

		String estado = dto.getEstado();
		if (Validator.isBlank(estado)) {
			errors.put("estado", "Estado é obrigatório.");
		}
		else if (!_UFS_VALIDAS.contains(estado.trim().toUpperCase())) {
			errors.put("estado", "Selecione um estado brasileiro válido.");
		}

		return errors;
	}

	private static boolean isTelefoneValido(String telefone) {
		if (telefone.length() != 10 && telefone.length() != 11) {
			return false;
		}
		if (telefone.matches("(\\d)\\1+")) {
			return false;
		}
		int ddd = Integer.parseInt(telefone.substring(0, 2));
		if (ddd < 11 || ddd > 99) {
			return false;
		}
		if (telefone.length() == 11 && telefone.charAt(2) != '9') {
			return false;
		}
		return true;
	}

	private static boolean isCpfValido(String cpf) {
		if (cpf.length() != 11 || cpf.matches("(\\d)\\1{10}")) {
			return false;
		}

		int soma = 0;
		for (int i = 0; i < 9; i++) {
			soma += Character.getNumericValue(cpf.charAt(i)) * (10 - i);
		}
		int resto = (soma * 10) % 11;
		if (resto == 10) {
			resto = 0;
		}
		if (resto != Character.getNumericValue(cpf.charAt(9))) {
			return false;
		}

		soma = 0;
		for (int i = 0; i < 10; i++) {
			soma += Character.getNumericValue(cpf.charAt(i)) * (11 - i);
		}
		resto = (soma * 10) % 11;
		if (resto == 10) {
			resto = 0;
		}
		return resto == Character.getNumericValue(cpf.charAt(10));
	}

	private static boolean isCnpjValido(String cnpj) {
		if (cnpj.length() != 14 || cnpj.matches("(\\d)\\1{13}")) {
			return false;
		}

		int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
		int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

		int soma = 0;
		for (int i = 0; i < 12; i++) {
			soma += Character.getNumericValue(cnpj.charAt(i)) * pesos1[i];
		}
		int resto = soma % 11;
		int dv1 = (resto < 2) ? 0 : (11 - resto);
		if (dv1 != Character.getNumericValue(cnpj.charAt(12))) {
			return false;
		}

		soma = 0;
		for (int i = 0; i < 13; i++) {
			soma += Character.getNumericValue(cnpj.charAt(i)) * pesos2[i];
		}
		resto = soma % 11;
		int dv2 = (resto < 2) ? 0 : (11 - resto);
		return dv2 == Character.getNumericValue(cnpj.charAt(13));
	}

}
