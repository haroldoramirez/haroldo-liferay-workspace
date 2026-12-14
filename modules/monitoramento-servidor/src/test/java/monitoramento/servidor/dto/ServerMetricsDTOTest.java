package monitoramento.servidor.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;

import java.util.List;
import java.util.Map;

import monitoramento.servidor.dto.ServerMetricsDTO.AlertaDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.DiscoDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.GarbageCollectorDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.MemoriaPoolDTO;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ServerMetricsDTOTest {

	@BeforeAll
	static void setUpClass() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveSerializarTodosOsCamposParaJSONObject() {
		ServerMetricsDTO dto = new ServerMetricsDTO();
		dto.setStatusGeral(ServerMetricsDTO.STATUS_ATENCAO);
		dto.setColetadoEm("2026-12-14T12:00:00Z");
		dto.setColetadoEmEpochMs(1797249600000L);
		dto.setAlertas(List.of(new AlertaDTO("ATENCAO", "CPU", "Carga elevada")));

		dto.getAmbiente().setHostname("srv-liferay-01");
		dto.getAmbiente().setLiferayVersion("7.4.3.132");
		dto.getAmbiente().setLiferayBuildNumber(7413);
		dto.getAmbiente().setUptimeFormatado("1d 02h 03m 04s");

		dto.getCpu().setProcessadoresDisponiveis(8);
		dto.getCpu().setUsoSistemaPercent(78.5);
		dto.getCpu().setUsoJvmPercent(34.2);

		dto.getMemoria().getHeap().setUsadoBytes(512_000_000L);
		dto.getMemoria().getHeap().setMaximoBytes(1_024_000_000L);
		dto.getMemoria().getHeap().setUsoPercent(50.0);
		dto.getMemoria().getFisica().setDisponivel(true);
		dto.getMemoria().getFisica().setTotalBytes(16_000_000_000L);

		MemoriaPoolDTO pool = new MemoriaPoolDTO();
		pool.setNome("Metaspace");
		pool.setTipo("NON_HEAP");
		pool.setUsadoBytes(120_000_000L);
		dto.getMemoria().setPools(List.of(pool));

		dto.getThreads().setAtivas(120);
		dto.getThreads().setPico(150);
		dto.getThreads().setPorEstado(Map.of("RUNNABLE", 40, "WAITING", 80));

		dto.getRequisicoes().setTotalRequisicoes(12500L);
		dto.getRequisicoes().setRequisicoesPorSegundo(18.4);
		dto.getRequisicoes().setRequisicoesUltimoMinuto(950L);
		dto.getRequisicoes().setEmAndamento(6);
		dto.getRequisicoes().setTotalErros(3L);
		dto.getRequisicoes().setFonte("Tomcat JMX + Filtro HTTP");

		GarbageCollectorDTO gc = new GarbageCollectorDTO();
		gc.setNome("G1 Young Generation");
		gc.setExecucoes(42);
		gc.setTempoTotalMs(420);
		gc.setTempoMedioMs(10.0);
		dto.setGarbageCollectors(List.of(gc));

		DiscoDTO disco = new DiscoDTO();
		disco.setCaminho("C:\\");
		disco.setTotalBytes(500_000_000_000L);
		disco.setUsoPercent(62.4);
		dto.setDiscos(List.of(disco));

		JSONObject json = dto.toJSONObject();

		assertEquals("ATENCAO", json.getString("statusGeral"));
		assertEquals("srv-liferay-01", json.getJSONObject("ambiente").getString("hostname"));
		assertEquals(8, json.getJSONObject("cpu").getInt("processadoresDisponiveis"));
		assertEquals(78.5, json.getJSONObject("cpu").getDouble("usoSistemaPercent"));
		assertTrue(json.getJSONObject("memoria").getJSONObject("fisica").getBoolean("disponivel"));
		assertEquals(120, json.getJSONObject("threads").getInt("ativas"));
		assertEquals(40, json.getJSONObject("threads").getJSONObject("porEstado").getInt("RUNNABLE"));
		assertEquals(12500L, json.getJSONObject("requisicoes").getLong("totalRequisicoes"));
		assertEquals(18.4, json.getJSONObject("requisicoes").getDouble("requisicoesPorSegundo"));
		assertEquals(6, json.getJSONObject("requisicoes").getInt("emAndamento"));

		JSONArray alertas = json.getJSONArray("alertas");
		assertEquals(1, alertas.length());
		assertEquals("CPU", alertas.getJSONObject(0).getString("categoria"));

		assertEquals(1, json.getJSONArray("garbageCollectors").length());
		assertEquals(1, json.getJSONArray("discos").length());
	}

}
