package relatorio.sorteio.instantaneo.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.testutil.InMemoryJSONFactory;

class RelatorioSorteioConsultaDTOTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveDesserializarENormalizarCamposDoJson() throws Exception {
		JSONObject json = JSONFactoryUtil.createJSONObject(
			"{\"codigoCampanha\":\"  CAMP-2026-01  \"," +
			"\"dataInicio\":\" 2026-01-01 \"," +
			"\"dataFim\":\" 2026-01-31 \"," +
			"\"hash\":\" abc123 \"}");

		RelatorioSorteioConsultaDTO dto =
			RelatorioSorteioConsultaDTO.fromJSONObject(json);

		assertEquals("CAMP-2026-01", dto.getCodigoCampanha());
		assertEquals("2026-01-01", dto.getDataInicio());
		assertEquals("2026-01-31", dto.getDataFim());
		assertEquals("abc123", dto.getHash());
	}

	@Test
	void deveRetornarDtoVazioQuandoJsonForNulo() {
		RelatorioSorteioConsultaDTO dto =
			RelatorioSorteioConsultaDTO.fromJSONObject(null);

		assertNull(dto.getCodigoCampanha());
		assertNull(dto.getDataInicio());
		assertNull(dto.getDataFim());
		assertNull(dto.getHash());
	}

	@Test
	void deveSerializarParaJsonObject() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"CAMP-01", "2026-02-01", "2026-02-28", "hash-xyz");

		JSONObject json = dto.toJSONObject();

		assertEquals("CAMP-01", json.getString("codigoCampanha"));
		assertEquals("2026-02-01", json.getString("dataInicio"));
		assertEquals("2026-02-28", json.getString("dataFim"));
		assertEquals("hash-xyz", json.getString("hash"));
	}

}
