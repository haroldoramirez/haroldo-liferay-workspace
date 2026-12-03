package relatorio.sorteio.instantaneo.util;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RequisicaoHashGeneratorTest {

	@Test
	void deveGerarHashSha256HexadecimalDe64Caracteres() {
		String hash = RequisicaoHashGenerator.gerarHash();

		assertNotNull(hash);
		assertTrue(hash.matches("^[0-9a-f]{64}$"));
	}

	@Test
	void deveGerarHashesUnicosEntreChamadas() {
		String hash1 = RequisicaoHashGenerator.gerarHash();
		String hash2 = RequisicaoHashGenerator.gerarHash();

		assertNotEquals(hash1, hash2);
	}

}
