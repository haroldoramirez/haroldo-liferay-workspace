package angular.liferay.start.portlet.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import angular.liferay.start.portlet.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CadastroDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveConverterDeJSONObjectNormalizandoCampos() throws Exception {
		JSONObject json = JSONFactoryUtil.createJSONObject(
			"{\"nomeRazaoSocial\":\"  Maria da Silva  \"," +
			"\"telefone\":\"(11) 98765-4321\"," +
			"\"cpfCnpj\":\"529.982.247-25\"," +
			"\"dataNascimento\":\" 1990-05-15 \"," +
			"\"estado\":\" sp \"," +
			"\"hash\":\" abc123hash \"}");

		CadastroDTO dto = CadastroDTO.fromJSONObject(json);

		assertEquals("Maria da Silva", dto.getNomeRazaoSocial());
		assertEquals("11987654321", dto.getTelefone());
		assertEquals("52998224725", dto.getCpfCnpj());
		assertEquals("1990-05-15", dto.getDataNascimento());
		assertEquals("SP", dto.getEstado());
		assertEquals("abc123hash", dto.getHash());
	}

	@Test
	void deveRetornarDTOVazioQuandoJSONForNulo() {
		CadastroDTO dto = CadastroDTO.fromJSONObject(null);

		assertNull(dto.getNomeRazaoSocial());
		assertNull(dto.getTelefone());
		assertNull(dto.getCpfCnpj());
		assertNull(dto.getDataNascimento());
		assertNull(dto.getEstado());
		assertNull(dto.getHash());
	}

	@Test
	void deveSerializarParaJSONObjectEToString() {
		CadastroDTO dto = new CadastroDTO(
			"Empresa Exemplo Ltda", "1133334444", "11222333000181",
			"2000-01-10", "MG", "hash-teste-123");

		JSONObject json = dto.toJSONObject();

		assertEquals("Empresa Exemplo Ltda", json.getString("nomeRazaoSocial"));
		assertEquals("1133334444", json.getString("telefone"));
		assertEquals("11222333000181", json.getString("cpfCnpj"));
		assertEquals("2000-01-10", json.getString("dataNascimento"));
		assertEquals("MG", json.getString("estado"));
		assertEquals("hash-teste-123", json.getString("hash"));
		assertTrue(dto.toString().contains("Empresa Exemplo Ltda"));
		assertTrue(dto.toString().contains("MG"));
		assertTrue(dto.toString().contains("hash-teste-123"));
	}

}
