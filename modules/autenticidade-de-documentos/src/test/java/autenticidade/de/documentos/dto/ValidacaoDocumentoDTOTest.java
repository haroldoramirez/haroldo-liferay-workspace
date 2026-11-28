package autenticidade.de.documentos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import autenticidade.de.documentos.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ValidacaoDocumentoDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveSerializarParaJSONObjectEToString() {
		ValidacaoDocumentoDTO dto = new ValidacaoDocumentoDTO(
			"certidao.pdf", "application/pdf", 2048L, "abc123def456");

		JSONObject json = dto.toJSONObject();

		assertEquals("certidao.pdf", json.getString("nomeArquivo"));
		assertEquals("application/pdf", json.getString("tipoConteudo"));
		assertEquals(2048L, json.getLong("tamanhoBytes"));
		assertEquals("abc123def456", json.getString("hashSha256"));
		assertTrue(dto.toString().contains("certidao.pdf"));
		assertTrue(dto.toString().contains("abc123def456"));
	}

}