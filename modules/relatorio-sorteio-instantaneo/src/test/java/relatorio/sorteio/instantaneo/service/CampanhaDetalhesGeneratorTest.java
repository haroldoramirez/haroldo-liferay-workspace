package relatorio.sorteio.instantaneo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.dto.CampanhaDetalhesDTO;

class CampanhaDetalhesGeneratorTest {

	@Test
	void deveGerarDetalhesAleatoriosConsistentesParaCodigoInformado() {
		CampanhaDetalhesGenerator generator = new CampanhaDetalhesGenerator();

		CampanhaDetalhesDTO detalhes = generator.gerarDetalhes(
			"2026001", new Random(42L));

		assertEquals("2026001", detalhes.getCodigo());
		assertNotNull(detalhes.getNome());
		assertFalse(detalhes.getNome().isBlank());
		assertTrue(detalhes.getNome().contains("#2026001"));
		assertTrue(detalhes.getQuantidadeMaximaPremios() >= 50);
		assertTrue(detalhes.getQuantidadeMaximaPremios() <= 1000);
		assertTrue(detalhes.getQuantidadePremiados() >= 0);
		assertTrue(
			detalhes.getQuantidadePremiados() <=
				detalhes.getQuantidadeMaximaPremios());
	}

}
