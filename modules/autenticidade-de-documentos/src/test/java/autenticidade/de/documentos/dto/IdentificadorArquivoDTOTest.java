package autenticidade.de.documentos.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import autenticidade.de.documentos.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class IdentificadorArquivoDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveConverterDeJSONObjectNormalizandoCampos() throws Exception {
		JSONObject json = JSONFactoryUtil.createJSONObject(
			"{\"codigoVerificador\":\"  01234567  \"," +
			"\"codigoCrc\":\"  8A9B0C1D  \"}");

		IdentificadorArquivoDTO dto =
			IdentificadorArquivoDTO.fromJSONObject(json);

		assertEquals("01234567", dto.getCodigoVerificador());
		assertEquals("8A9B0C1D", dto.getCodigoCrc());
	}

	@Test
	void deveRetornarDTOVazioQuandoJSONForNulo() {
		IdentificadorArquivoDTO dto =
			IdentificadorArquivoDTO.fromJSONObject(null);

		assertNull(dto.getCodigoVerificador());
		assertNull(dto.getCodigoCrc());
	}

	@Test
	void deveSerializarParaJSONObjectEToString() {
		IdentificadorArquivoDTO dto = new IdentificadorArquivoDTO(
			"01234567", "8A9B0C1D");

		JSONObject json = dto.toJSONObject();

		assertEquals("01234567", json.getString("codigoVerificador"));
		assertEquals("8A9B0C1D", json.getString("codigoCrc"));
		assertTrue(dto.toString().contains("01234567"));
		assertTrue(dto.toString().contains("8A9B0C1D"));
	}

}