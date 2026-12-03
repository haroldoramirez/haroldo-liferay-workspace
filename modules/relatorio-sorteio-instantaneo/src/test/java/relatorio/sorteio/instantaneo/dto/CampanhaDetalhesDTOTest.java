package relatorio.sorteio.instantaneo.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.testutil.InMemoryJSONFactory;

class CampanhaDetalhesDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveDesserializarESerializarDetalhesDaCampanha() throws Exception {
		JSONObject json = JSONFactoryUtil.createJSONObject(
			"{\"codigo\":\" 2026001 \"," +
			"\"nome\":\" Campanha Verão \"," +
			"\"quantidadeMaximaPremios\":500," +
			"\"quantidadePremiados\":125}");

		CampanhaDetalhesDTO dto = CampanhaDetalhesDTO.fromJSONObject(json);

		assertEquals("2026001", dto.getCodigo());
		assertEquals("Campanha Verão", dto.getNome());
		assertEquals(500, dto.getQuantidadeMaximaPremios());
		assertEquals(125, dto.getQuantidadePremiados());

		JSONObject serialized = dto.toJSONObject();

		assertEquals("2026001", serialized.getString("codigo"));
		assertEquals("Campanha Verão", serialized.getString("nome"));
		assertEquals(500, serialized.getInt("quantidadeMaximaPremios"));
		assertEquals(125, serialized.getInt("quantidadePremiados"));
	}

	@Test
	void deveRetornarDtoVazioQuandoJsonForNulo() {
		CampanhaDetalhesDTO dto = CampanhaDetalhesDTO.fromJSONObject(null);

		assertNull(dto.getCodigo());
		assertNull(dto.getNome());
		assertEquals(0, dto.getQuantidadeMaximaPremios());
		assertEquals(0, dto.getQuantidadePremiados());
	}

}
