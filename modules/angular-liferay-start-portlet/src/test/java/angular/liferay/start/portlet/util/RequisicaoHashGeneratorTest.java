package angular.liferay.start.portlet.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RequisicaoHashGeneratorTest {

	@Test
	void deveGerarHashSha256HexValidoDe64Caracteres() {
		String hash = RequisicaoHashGenerator.gerarHash();

		assertNotNull(hash);
		assertEquals(64, hash.length());
		assertTrue(hash.matches("^[0-9a-f]{64}$"));
	}

	@Test
	void deveGerarHashesDiferentesParaCadaChamada() {
		String hash1 = RequisicaoHashGenerator.gerarHash();
		String hash2 = RequisicaoHashGenerator.gerarHash();

		assertNotEquals(hash1, hash2);
	}

}
