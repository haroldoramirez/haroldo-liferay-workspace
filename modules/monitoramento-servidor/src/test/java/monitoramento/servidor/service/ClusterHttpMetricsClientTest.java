package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.IOException;
import java.util.List;

import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider;
import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider.NodeEndpoint;
import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.service.ClusterHttpMetricsClient.GcExecutionResult;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ClusterHttpMetricsClientTest {

	@BeforeAll
	static void setUpClass() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveExecutarEmModoNoUnicoQuandoClusterHttpEstiverDesabilitado() {
		ServerMetricsCollector localCollector = mock(ServerMetricsCollector.class);
		ServerMetricsDTO local = criarMetricasNo("local-host", ServerMetricsDTO.STATUS_SAUDAVEL, 25.0, 40.0, 12L, 500L, 120L, 3);
		when(localCollector.collect(any())).thenReturn(local);

		MonitoramentoServidorConfigurationProvider config = new MonitoramentoServidorConfigurationProvider();
		config.applyValues(false, null, "", 3000);

		ClusterHttpMetricsClient client = new ClusterHttpMetricsClient(localCollector, config);
		ClusterMetricsDTO cluster = client.collectClusterMetrics("Apache Tomcat/9.0");

		assertFalse(cluster.isModoCluster());
		assertEquals(1, cluster.getTotalNos());
		assertEquals(1, cluster.getNosOnline());
		assertEquals(12L, cluster.getResumoCluster().getRequisicoesPorSegundoTotal());
		assertEquals(500L, cluster.getResumoCluster().getRequisicoesTotalCluster());
	}

	@Test
	void deveConsultar9NosEmParaleloEAggregarRequisicoesEStatus() {
		MonitoramentoServidorConfigurationProvider config = new MonitoramentoServidorConfigurationProvider();
		String[] urls = new String[] {
			"Nó 01|http://10.0.0.11:8080",
			"Nó 02|http://10.0.0.12:8080",
			"Nó 03|http://10.0.0.13:8080",
			"Nó 04|http://10.0.0.14:8080",
			"Nó 05|http://10.0.0.15:8080",
			"Nó 06|http://10.0.0.16:8080",
			"Nó 07|http://10.0.0.17:8080",
			"Nó 08|http://10.0.0.18:8080",
			"Nó 09|http://10.0.0.19:8080"
		};
		config.applyValues(true, urls, "tok-9-nos", 2000);

		ClusterHttpMetricsClient client = new ClusterHttpMetricsClient(mock(ServerMetricsCollector.class), config) {
			@Override
			protected HttpResponseResult executeHttpGet(String url, String token, int timeoutMs) throws Exception {
				assertEquals("tok-9-nos", token);
				if (url.contains("10.0.0.19")) {
					throw new IOException("Connection refused");
				}
				String status = url.contains("10.0.0.18")
					? ServerMetricsDTO.STATUS_ATENCAO
					: ServerMetricsDTO.STATUS_SAUDAVEL;
				ServerMetricsDTO dto = criarMetricasNo(url, status, 30.0, 50.0, 10L, 1000L, 600L, 2);

				JSONObject payload = JSONFactoryUtil.createJSONObject();
				payload.put("success", true);
				payload.put("metricas", dto.toJSONObject());
				return new HttpResponseResult(200, payload.toString());
			}
		};

		ClusterMetricsDTO cluster = client.collectClusterMetrics(null);

		assertTrue(cluster.isModoCluster());
		assertEquals(9, cluster.getTotalNos());
		assertEquals(8, cluster.getNosOnline());
		assertEquals(1, cluster.getNosOffline());
		assertEquals(7, cluster.getNosSaudaveis());
		assertEquals(1, cluster.getNosAtencao());
		assertEquals(ServerMetricsDTO.STATUS_CRITICO, cluster.getStatusGeral());

		assertEquals(80L, cluster.getResumoCluster().getRequisicoesPorSegundoTotal());
		assertEquals(8000L, cluster.getResumoCluster().getRequisicoesTotalCluster());
		assertEquals(4800L, cluster.getResumoCluster().getRequisicoesUltimoMinutoTotal());
		assertEquals(16, cluster.getResumoCluster().getRequisicoesEmAndamentoTotal());
	}

	@Test
	void devePreservarTrafegoDeRequisicoesCom1NoOnlineE12Offline() {
		MonitoramentoServidorConfigurationProvider config = new MonitoramentoServidorConfigurationProvider();
		String[] urls = new String[13];
		urls[0] = "Nó Local|http://127.0.0.1:8080";
		for (int i = 1; i < 13; i++) {
			urls[i] = "Nó Offline " + i + "|http://10.99.0." + (10 + i) + ":8080";
		}
		config.applyValues(true, urls, "tok-13-nos", 1500);

		ClusterHttpMetricsClient client = new ClusterHttpMetricsClient(mock(ServerMetricsCollector.class), config) {
			@Override
			protected HttpResponseResult executeHttpGet(String url, String token, int timeoutMs) throws Exception {
				if (!url.contains("127.0.0.1")) {
					throw new IOException("Connection refused");
				}
				ServerMetricsDTO dto = criarMetricasNo(
					"local-node", ServerMetricsDTO.STATUS_SAUDAVEL, 42.0, 58.0, 240L, 18500L, 6200L, 14);
				JSONObject payload = JSONFactoryUtil.createJSONObject();
				payload.put("success", true);
				payload.put("metricas", dto.toJSONObject());
				return new HttpResponseResult(200, payload.toString());
			}
		};

		ClusterMetricsDTO cluster = client.collectClusterMetrics(null);

		assertTrue(cluster.isModoCluster());
		assertEquals(13, cluster.getTotalNos());
		assertEquals(1, cluster.getNosOnline());
		assertEquals(12, cluster.getNosOffline());
		assertEquals(240L, cluster.getResumoCluster().getRequisicoesPorSegundoTotal());
		assertEquals(18500L, cluster.getResumoCluster().getRequisicoesTotalCluster());
		assertEquals(6200L, cluster.getResumoCluster().getRequisicoesUltimoMinutoTotal());
		assertEquals(14, cluster.getResumoCluster().getRequisicoesEmAndamentoTotal());
	}

	@Test
	void deveAcionarGcRemotoEmNoEspecificoDoCluster() {
		MonitoramentoServidorConfigurationProvider config = new MonitoramentoServidorConfigurationProvider();
		config.applyValues(
			true,
			new String[] { "Nó 01|http://10.0.0.11:8080", "Nó 02|http://10.0.0.12:8080" },
			"secret",
			3000);

		ClusterHttpMetricsClient client = new ClusterHttpMetricsClient(mock(ServerMetricsCollector.class), config) {
			@Override
			protected HttpResponseResult executeHttpPost(String url, String token, int timeoutMs) {
				assertEquals("http://10.0.0.12:8080/o/monitoramento-servidor-node/gc", url);
				assertEquals("secret", token);

				JSONObject body = JSONFactoryUtil.createJSONObject();
				body.put("success", true);
				body.put("message", "GC remoto OK");
				body.put("heapAntesBytes", 800_000_000L);
				body.put("heapDepoisBytes", 500_000_000L);
				body.put("memoriaLiberadaBytes", 300_000_000L);
				body.put("metricas", new ServerMetricsDTO().toJSONObject());
				return new HttpResponseResult(200, body.toString());
			}
		};

		GcExecutionResult result = client.executeGcOnNode("no-02", null);

		assertTrue(result.isSuccess());
		assertEquals("no-02", result.getNodeId());
		assertEquals("Nó 02", result.getNodeNome());
		assertEquals(300_000_000L, result.getMemoriaLiberadaBytes());
	}

	@Test
	void deveInterpretarUrlsDeNosComESemApelido() {
		List<NodeEndpoint> parsed = MonitoramentoServidorConfigurationProvider.parseNodes(new String[] {
			"Liferay-A|http://10.0.0.11:8080/",
			"https://10.0.0.12:8443",
			"invalido-sem-http",
			"   "
		});

		assertEquals(2, parsed.size());
		assertEquals("no-01", parsed.get(0).getId());
		assertEquals("Liferay-A", parsed.get(0).getNome());
		assertEquals("http://10.0.0.11:8080", parsed.get(0).getBaseUrl());
		assertEquals("no-02", parsed.get(1).getId());
		assertEquals("Nó 02", parsed.get(1).getNome());
		assertEquals("https://10.0.0.12:8443", parsed.get(1).getBaseUrl());
	}

	private ServerMetricsDTO criarMetricasNo(
		String hostname, String status, double cpu, double heapPct,
		long rps, long totalReq, long reqMin, int emAndamento) {

		ServerMetricsDTO dto = new ServerMetricsDTO();
		dto.setStatusGeral(status);
		dto.getAmbiente().setHostname(hostname);
		dto.getCpu().setUsoSistemaPercent(cpu);
		dto.getCpu().setUsoJvmPercent(cpu / 2.0);
		dto.getMemoria().getHeap().setUsadoBytes(500_000_000L);
		dto.getMemoria().getHeap().setMaximoBytes(1_000_000_000L);
		dto.getMemoria().getHeap().setUsoPercent(heapPct);
		dto.getRequisicoes().setRequisicoesPorSegundo(rps);
		dto.getRequisicoes().setTotalRequisicoes(totalReq);
		dto.getRequisicoes().setRequisicoesUltimoMinuto(reqMin);
		dto.getRequisicoes().setEmAndamento(emAndamento);
		return dto;
	}

}
