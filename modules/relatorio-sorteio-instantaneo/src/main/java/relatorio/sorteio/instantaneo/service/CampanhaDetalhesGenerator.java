package relatorio.sorteio.instantaneo.service;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import relatorio.sorteio.instantaneo.dto.CampanhaDetalhesDTO;

/**
 * Gera dados aleatórios simulados de uma campanha de sorteio instantâneo
 * enquanto a integração com a fonte real de dados não é conectada.
 */
public class CampanhaDetalhesGenerator {

	private static final int _MAX_PREMIOS_LIMITE_INFERIOR = 50;
	private static final int _MAX_PREMIOS_LIMITE_SUPERIOR = 1000;

	private static final List<String> _NOMES_BASE = List.of(
		"Sorteio Instantâneo Premiado",
		"Campanha Raspadinha Digital",
		"Festival de Prêmios na Hora",
		"Promoção Giro da Sorte",
		"Semana Relâmpago de Prêmios",
		"Campanha Cliente Premiado",
		"Super Sorteio Instantâneo",
		"Clube de Vantagens Premiado");

	private static final List<String> _EDICOES = List.of(
		"Edição Especial",
		"Edição Verão",
		"Edição Aniversário",
		"Edição Nacional",
		"Edição Ouro",
		"Edição Prime");

	public CampanhaDetalhesDTO gerarDetalhes(String codigoCampanha) {
		return gerarDetalhes(codigoCampanha, ThreadLocalRandom.current());
	}

	protected CampanhaDetalhesDTO gerarDetalhes(
		String codigoCampanha, Random random) {

		String nomeBase = _NOMES_BASE.get(random.nextInt(_NOMES_BASE.size()));
		String edicao = _EDICOES.get(random.nextInt(_EDICOES.size()));
		String nome = nomeBase + " - " + edicao + " #" + codigoCampanha;

		int quantidadeMaximaPremios =
			_MAX_PREMIOS_LIMITE_INFERIOR +
				random.nextInt(
					(_MAX_PREMIOS_LIMITE_SUPERIOR -
						_MAX_PREMIOS_LIMITE_INFERIOR) + 1);

		int quantidadePremiados = random.nextInt(quantidadeMaximaPremios + 1);

		return new CampanhaDetalhesDTO(
			codigoCampanha, nome, quantidadeMaximaPremios, quantidadePremiados);
	}

}
