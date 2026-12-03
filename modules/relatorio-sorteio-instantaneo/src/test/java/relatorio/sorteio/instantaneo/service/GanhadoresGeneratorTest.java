package relatorio.sorteio.instantaneo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.dto.GanhadorDTO;

class GanhadoresGeneratorTest {

	@Test
	void deveGerarListaComQuantidadeSolicitadaEDadosPreenchidos() {
		GanhadoresGenerator generator = new GanhadoresGenerator();

		List<GanhadorDTO> ganhadores = generator.gerarGanhadores(
			"2026001", "2026-01-01", "2026-01-31", 15, new Random(7L));

		assertEquals(15, ganhadores.size());

		GanhadorDTO primeiro = ganhadores.get(0);
		assertEquals(1, primeiro.getOrdem());
		assertEquals("2026001", primeiro.getCodigoCampanha());
		assertFalse(primeiro.getNomeGanhador().isBlank());
		assertTrue(primeiro.getCpf().startsWith("***."));
		assertTrue(primeiro.getEmail().contains("@exemplo.com.br"));
		assertFalse(primeiro.getPremio().isBlank());
		assertTrue(primeiro.getNumeroSorte().startsWith("2026001-"));
		assertFalse(primeiro.getDataPremiacao().isBlank());
		assertFalse(primeiro.getStatusEntrega().isBlank());
	}

	@Test
	void deveLimitarQuantidadeEntreZeroEMil() {
		GanhadoresGenerator generator = new GanhadoresGenerator();

		assertTrue(
			generator.gerarGanhadores(
				"2026001", "2026-01-01", "2026-01-01", -5, new Random(1L)
			).isEmpty());

		assertEquals(
			1000,
			generator.gerarGanhadores(
				"2026001", "2026-01-01", "2026-01-01", 5000, new Random(1L)
			).size());
	}

}
