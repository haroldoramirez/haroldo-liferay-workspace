package mapa.biogas.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import mapa.biogas.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlantaBiogasDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveConverterDeEParaJSONObjectComOsCincoCamposDoContrato()
		throws Exception {

		JSONObject input = JSONFactoryUtil.createJSONObject(
			"{\"id\":42,\"nome\":\"  Usina Teste  \"," +
			"\"latitude\":-25.4081,\"longitude\":-54.5889," +
			"\"codigo\":\"  BIO-PR-042  \"}");

		PlantaBiogasDTO dto = PlantaBiogasDTO.fromJSONObject(input);

		assertEquals(42L, dto.getId());
		assertEquals("Usina Teste", dto.getNome());
		assertEquals(-25.4081, dto.getLatitude(), 0.0001);
		assertEquals(-54.5889, dto.getLongitude(), 0.0001);
		assertEquals("BIO-PR-042", dto.getCodigo());

		JSONObject output = dto.toJSONObject();

		assertEquals(5, output.length());
		assertEquals(42L, output.getLong("id"));
		assertEquals("Usina Teste", output.getString("nome"));
		assertEquals(-25.4081, output.getDouble("latitude"), 0.0001);
		assertEquals(-54.5889, output.getDouble("longitude"), 0.0001);
		assertEquals("BIO-PR-042", output.getString("codigo"));
	}

}
