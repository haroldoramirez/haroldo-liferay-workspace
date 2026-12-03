package relatorio.sorteio.instantaneo.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import relatorio.sorteio.instantaneo.dto.GanhadorDTO;

/**
 * Gera uma lista aleatória de ganhadores para a exportação XLSX enquanto a
 * integração com a base real de sorteios não é conectada.
 */
public class GanhadoresGenerator {

	private static final DateTimeFormatter _DATA_HORA_FORMATTER =
		DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

	private static final int _MAX_GANHADORES = 1000;

	private static final List<String> _NOMES = List.of(
		"Ana Paula", "Bruno Henrique", "Camila", "Carlos Eduardo", "Daniela",
		"Eduardo", "Fernanda", "Gabriel", "Helena", "Igor", "Juliana",
		"Lucas", "Mariana", "Natália", "Pedro", "Rafael", "Sabrina",
		"Thiago", "Vanessa", "Vinícius");

	private static final List<String> _SOBRENOMES = List.of(
		"Silva", "Santos", "Oliveira", "Souza", "Rodrigues", "Ferreira",
		"Alves", "Pereira", "Lima", "Gomes", "Costa", "Ribeiro", "Martins",
		"Carvalho", "Almeida", "Melo");

	private static final List<String> _PREMIOS = List.of(
		"Pix Instantâneo R$ 50,00",
		"Pix Instantâneo R$ 100,00",
		"Vale-Compras R$ 200,00",
		"Vale-Compras R$ 500,00",
		"Voucher Digital R$ 150,00",
		"Kit Brinde Exclusivo",
		"Fone Bluetooth Sem Fio",
		"Smartwatch Esportivo");

	private static final List<String> _STATUS_ENTREGA = List.of(
		"Entregue", "Em Processamento", "Pendente");

	public List<GanhadorDTO> gerarGanhadores(
		String codigoCampanha, String dataInicioIso, String dataFimIso,
		int quantidade) {

		return gerarGanhadores(
			codigoCampanha, dataInicioIso, dataFimIso, quantidade,
			ThreadLocalRandom.current());
	}

	protected List<GanhadorDTO> gerarGanhadores(
		String codigoCampanha, String dataInicioIso, String dataFimIso,
		int quantidade, Random random) {

		int total = Math.max(0, Math.min(quantidade, _MAX_GANHADORES));
		List<GanhadorDTO> ganhadores = new ArrayList<>(total);

		LocalDate dataInicio = LocalDate.parse(dataInicioIso);
		LocalDate dataFim = LocalDate.parse(dataFimIso);
		long diasIntervalo = ChronoUnit.DAYS.between(dataInicio, dataFim);

		for (int i = 1; i <= total; i++) {
			String primeiroNome = _NOMES.get(random.nextInt(_NOMES.size()));
			String sobrenome = _SOBRENOMES.get(
				random.nextInt(_SOBRENOMES.size()));
			String nomeCompleto = primeiroNome + " " + sobrenome;

			String cpf = String.format(
				"***.%03d.%03d-**", random.nextInt(1000), random.nextInt(1000));

			String emailUser = normalizarEmail(primeiroNome, sobrenome) + i;
			String email = emailUser + "@exemplo.com.br";

			String premio = _PREMIOS.get(random.nextInt(_PREMIOS.size()));
			String numeroSorte = String.format(
				"%s-%06d", codigoCampanha, 100000 + random.nextInt(900000));

			long offsetDias = diasIntervalo > 0 ?
				Math.floorMod(random.nextLong(), diasIntervalo + 1) : 0L;
			LocalDate dataSorteio = dataInicio.plusDays(offsetDias);
			LocalTime horaSorteio = LocalTime.of(
				random.nextInt(24), random.nextInt(60), random.nextInt(60));
			String dataPremiacao = LocalDateTime.of(
				dataSorteio, horaSorteio).format(_DATA_HORA_FORMATTER);

			String statusEntrega = _STATUS_ENTREGA.get(
				random.nextInt(_STATUS_ENTREGA.size()));

			ganhadores.add(
				new GanhadorDTO(
					i, codigoCampanha, nomeCompleto, cpf, email, premio,
					numeroSorte, dataPremiacao, statusEntrega));
		}

		return ganhadores;
	}

	private String normalizarEmail(String primeiroNome, String sobrenome) {
		String base = (primeiroNome.split("\\s+")[0] + "." + sobrenome)
			.toLowerCase(Locale.ROOT);
		String normalized = Normalizer.normalize(base, Normalizer.Form.NFD);
		return normalized.replaceAll("[^a-z.]", "");
	}

}
