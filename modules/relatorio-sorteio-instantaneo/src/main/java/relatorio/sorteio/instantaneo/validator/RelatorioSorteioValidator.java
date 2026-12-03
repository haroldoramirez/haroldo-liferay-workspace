package relatorio.sorteio.instantaneo.validator;

import com.liferay.portal.kernel.util.Validator;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import relatorio.sorteio.instantaneo.dto.RelatorioSorteioConsultaDTO;

/**
 * Validação de regras de negócio no backend para os parâmetros da consulta
 * do relatório de sorteio instantâneo.
 */
public class RelatorioSorteioValidator {

	private static final int _CODIGO_CAMPANHA_MAX_LENGTH = 50;
	private static final Pattern _CODIGO_CAMPANHA_PATTERN = Pattern.compile(
		"^\\d+$");

	private RelatorioSorteioValidator() {
	}

	public static Map<String, String> validate(
		RelatorioSorteioConsultaDTO dto) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (dto == null) {
			errors.put("payload", "Parâmetros da consulta não informados.");
			return errors;
		}

		String codigoCampanha = dto.getCodigoCampanha();

		if (Validator.isBlank(codigoCampanha)) {
			errors.put(
				"codigoCampanha", "Código da Campanha é obrigatório.");
		}
		else {
			String trimmed = codigoCampanha.trim();

			if (trimmed.length() > _CODIGO_CAMPANHA_MAX_LENGTH) {
				errors.put(
					"codigoCampanha",
					"Código da Campanha deve possuir no máximo 50 caracteres.");
			}
			else if (!_CODIGO_CAMPANHA_PATTERN.matcher(trimmed).matches()) {
				errors.put(
					"codigoCampanha",
					"Código da Campanha deve conter apenas números.");
			}
		}

		LocalDate parsedDataInicio = null;
		String dataInicio = dto.getDataInicio();

		if (Validator.isBlank(dataInicio)) {
			errors.put("dataInicio", "Data de Início é obrigatória.");
		}
		else {
			try {
				parsedDataInicio = LocalDate.parse(dataInicio.trim());
			}
			catch (DateTimeParseException dtpe) {
				errors.put(
					"dataInicio",
					"Data de Início inválida. Use o formato YYYY-MM-DD.");
			}
		}

		LocalDate parsedDataFim = null;
		String dataFim = dto.getDataFim();

		if (Validator.isBlank(dataFim)) {
			errors.put("dataFim", "Data do Fim é obrigatória.");
		}
		else {
			try {
				parsedDataFim = LocalDate.parse(dataFim.trim());
			}
			catch (DateTimeParseException dtpe) {
				errors.put(
					"dataFim",
					"Data do Fim inválida. Use o formato YYYY-MM-DD.");
			}
		}

		if ((parsedDataInicio != null) && (parsedDataFim != null) &&
			parsedDataFim.isBefore(parsedDataInicio)) {

			errors.put(
				"dataFim",
				"Data do Fim não pode ser anterior à Data de Início.");
		}

		return errors;
	}

}
