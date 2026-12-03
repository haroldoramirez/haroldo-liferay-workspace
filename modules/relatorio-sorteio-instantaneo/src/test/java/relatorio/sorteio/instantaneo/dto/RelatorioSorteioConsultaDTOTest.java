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
			"{\"codigoCampanha\":\"  2026001  \"," +
			"\"dataInicio\":\" 2026-01-01 \"," +
			"\"dataFim\":\" 2026-01-31 \"}");

		RelatorioSorteioConsultaDTO dto =
			RelatorioSorteioConsultaDTO.fromJSONObject(json);

		assertEquals("2026001", dto.getCodigoCampanha());
		assertEquals("2026-01-01", dto.getDataInicio());
		assertEquals("2026-01-31", dto.getDataFim());
	}

	@Test
	void deveRetornarDtoVazioQuandoJsonForNulo() {
		RelatorioSorteioConsultaDTO dto =
			RelatorioSorteioConsultaDTO.fromJSONObject(null);

		assertNull(dto.getCodigoCampanha());
		assertNull(dto.getDataInicio());
		assertNull(dto.getDataFim());
	}

	@Test
	void deveSerializarParaJsonObject() {
		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO(
			"2026001", "2026-02-01", "2026-02-28");

		JSONObject json = dto.toJSONObject();

		assertEquals("2026001", json.getString("codigoCampanha"));
		assertEquals("2026-02-01", json.getString("dataInicio"));
		assertEquals("2026-02-28", json.getString("dataFim"));
	}

}
