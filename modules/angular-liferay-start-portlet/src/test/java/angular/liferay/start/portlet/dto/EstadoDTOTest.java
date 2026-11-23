package angular.liferay.start.portlet.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import angular.liferay.start.portlet.testutil.InMemoryJSONFactory;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EstadoDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveConverterDeJSONDoIbge() throws Exception {
		JSONObject ibgeJson = JSONFactoryUtil.createJSONObject(
			"{\"id\":35,\"sigla\":\" sp \",\"nome\":\" São Paulo \"}");

		EstadoDTO dto = EstadoDTO.fromIbgeJSONObject(ibgeJson);

		assertEquals(35L, dto.getId());
		assertEquals("SP", dto.getSigla());
		assertEquals("São Paulo", dto.getNome());
	}

	@Test
	void deveRetornarDTOVazioQuandoJSONForNulo() {
		EstadoDTO dto = EstadoDTO.fromIbgeJSONObject(null);

		assertEquals(0L, dto.getId());
		assertNull(dto.getSigla());
		assertNull(dto.getNome());
	}

	@Test
	void deveSerializarParaJSONObject() {
		EstadoDTO dto = new EstadoDTO(33L, "RJ", "Rio de Janeiro");

		JSONObject json = dto.toJSONObject();

		assertEquals(33L, json.getLong("id"));
		assertEquals("RJ", json.getString("sigla"));
		assertEquals("Rio de Janeiro", json.getString("nome"));
	}

}
