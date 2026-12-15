package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.management.Attribute;
import javax.management.AttributeList;
import javax.management.AttributeNotFoundException;
import javax.management.DynamicMBean;
import javax.management.MBeanAttributeInfo;
import javax.management.MBeanInfo;
import javax.management.MBeanServer;
import javax.management.ObjectName;

import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.DiscoDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.RequisicoesDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServerMetricsCollectorTest {

	private ServerMetricsCollector collector;

	@BeforeEach
	void setUp() {
		collector = new ServerMetricsCollector();
	}

	@Test
	void deveColetarMetricasReaisDaJvmEDoSistema() {
		ServerMetricsDTO dto = collector.collect("Apache Tomcat/9.0.90");

		assertNotNull(dto);
		assertFalse(dto.getColetadoEm().isEmpty());
		assertTrue(dto.getColetadoEmEpochMs() > 0L);
		assertFalse(dto.getAmbiente().getHostname().isEmpty());
		assertFalse(dto.getAmbiente().getSistemaOperacional().isEmpty());
		assertFalse(dto.getAmbiente().getJavaVersion().isEmpty());
		assertEquals("Apache Tomcat/9.0.90", dto.getAmbiente().getServidorAplicacao());
		assertTrue(dto.getCpu().getProcessadoresDisponiveis() > 0);
		assertTrue(dto.getMemoria().getHeap().getUsadoBytes() > 0L);
		assertTrue(dto.getThreads().getAtivas() > 0);
		assertTrue(dto.getClasses().getCarregadas() > 0);
		assertNotNull(dto.getStatusGeral());
	}

	@Test
	void deveClassificarComoSaudavelQuandoIndicadoresEstiveremNormais() {
		ServerMetricsDTO dto = criarSnapshotBase();

		collector.evaluateHealth(dto);

		assertEquals(ServerMetricsDTO.STATUS_SAUDAVEL, dto.getStatusGeral());
		assertTrue(dto.getAlertas().isEmpty());
	}

	@Test
	void deveClassificarComoAtencaoQuandoHeapOuCpuEstiveremElevados() {
		ServerMetricsDTO dto = criarSnapshotBase();
		dto.getMemoria().getHeap().setUsoPercent(82.5);
		dto.getCpu().setUsoSistemaPercent(78.0);

		collector.evaluateHealth(dto);

		assertEquals(ServerMetricsDTO.STATUS_ATENCAO, dto.getStatusGeral());
		assertEquals(2, dto.getAlertas().size());
		assertTrue(dto.getAlertas().stream().allMatch(
			a -> ServerMetricsDTO.STATUS_ATENCAO.equals(a.getNivel())));
	}

	@Test
	void deveClassificarComoCriticoQuandoHouverDeadlockOuLimitesCriticos() {
		ServerMetricsDTO dto = criarSnapshotBase();
		dto.getMemoria().getHeap().setUsoPercent(94.2);
		dto.getThreads().setDeadlocks(2);

		DiscoDTO disco = new DiscoDTO();
		disco.setCaminho("C:\\");
		disco.setUsoPercent(96.5);
		dto.setDiscos(List.of(disco));

		collector.evaluateHealth(dto);

		assertEquals(ServerMetricsDTO.STATUS_CRITICO, dto.getStatusGeral());
		assertEquals(3, dto.getAlertas().size());
		assertTrue(dto.getAlertas().stream().allMatch(
			a -> ServerMetricsDTO.STATUS_CRITICO.equals(a.getNivel())));
	}

	@Test
	void deveFormatarUptimeCorretamente() {
		assertEquals("00m 45s", ServerMetricsCollector.formatUptime(45_000L));
		assertEquals("02h 15m 08s", ServerMetricsCollector.formatUptime((2 * 3600 + 15 * 60 + 8) * 1000L));
		assertEquals("3d 04h 05m 06s", ServerMetricsCollector.formatUptime((3 * 86400 + 4 * 3600 + 5 * 60 + 6) * 1000L));
	}

	@Test
	void deveCalcularPercentualComSeguranca() {
		assertEquals(0.0, ServerMetricsCollector.calculatePercent(0L, 100L));
		assertEquals(0.0, ServerMetricsCollector.calculatePercent(50L, 0L));
		assertEquals(50.0, ServerMetricsCollector.calculatePercent(50L, 100L));
		assertEquals(100.0, ServerMetricsCollector.calculatePercent(200L, 100L));
	}

	@Test
	void deveDescobrirMBeansTomcatEmQualquerDominioESemDuplicar() throws Exception {
		MBeanServer serverA = mock(MBeanServer.class);
		MBeanServer serverB = mock(MBeanServer.class);

		ObjectName grpQuery = new ObjectName("*:type=GlobalRequestProcessor,*");
		ObjectName poolQuery = new ObjectName("*:type=ThreadPool,*");
		ObjectName procName = new ObjectName("CustomTomcat:type=GlobalRequestProcessor,name=\"http-nio-8080\"");
		ObjectName poolName = new ObjectName("CustomTomcat:type=ThreadPool,name=\"http-nio-8080\"");

		when(serverA.queryNames(grpQuery, null)).thenReturn(Set.of(procName));
		when(serverB.queryNames(grpQuery, null)).thenReturn(Set.of(procName));
		when(serverA.queryNames(poolQuery, null)).thenReturn(Set.of(poolName));
		when(serverB.queryNames(poolQuery, null)).thenReturn(Set.of(poolName));

		when(serverA.getAttribute(procName, "requestCount")).thenReturn(1250);
		when(serverA.getAttribute(procName, "errorCount")).thenReturn(4);
		when(serverA.getAttribute(procName, "processingTime")).thenReturn(25_000L);
		when(serverA.getAttribute(procName, "bytesSent")).thenReturn(102_400L);
		when(serverA.getAttribute(procName, "bytesReceived")).thenReturn(20_480L);
		when(serverA.getAttribute(poolName, "currentThreadsBusy")).thenReturn(12);

		RequestMetricsTracker isolatedTracker = new RequestMetricsTracker();
		TomcatRequestRateTracker isolatedRate = new TomcatRequestRateTracker();
		ServerMetricsCollector customCollector = new ServerMetricsCollector(isolatedTracker, isolatedRate) {
			@Override
			protected List<MBeanServer> discoverMBeanServers() {
				return List.of(serverA, serverB);
			}
		};

		RequisicoesDTO req = customCollector.collectRequisicoes();

		assertEquals(1250L, req.getTotalRequisicoes());
		assertEquals(4L, req.getTotalErros());
		assertEquals(12, req.getEmAndamento());
		assertEquals(102_400L, req.getBytesEnviados());
		assertEquals(20_480L, req.getBytesRecebidos());
		assertTrue(req.getFonte().contains("Tomcat JMX (1 conector(es))"));
	}

	@Test
	void deveConsultarMBeanRealComNomeEntreAspasNoPlatformMBeanServer() throws Exception {
		MBeanServer platform = ManagementFactory.getPlatformMBeanServer();
		ObjectName name = new ObjectName("Catalina:type=GlobalRequestProcessor,name=\"http-nio-8080-test\"");

		Map<String, Object> attrs = Map.of(
			"requestCount", 777,
			"errorCount", 2,
			"processingTime", 15_540L,
			"bytesSent", 50_000L,
			"bytesReceived", 10_000L);

		DynamicMBean tomcatModelMBean = new DynamicMBean() {
			@Override
			public Object getAttribute(String attribute) throws AttributeNotFoundException {
				if (!attrs.containsKey(attribute)) {
					throw new AttributeNotFoundException(attribute);
				}
				return attrs.get(attribute);
			}

			@Override
			public void setAttribute(Attribute attribute) {
			}

			@Override
			public AttributeList getAttributes(String[] attributes) {
				AttributeList list = new AttributeList();
				for (String attr : attributes) {
					if (attrs.containsKey(attr)) {
						list.add(new Attribute(attr, attrs.get(attr)));
					}
				}
				return list;
			}

			@Override
			public AttributeList setAttributes(AttributeList attributes) {
				return new AttributeList();
			}

			@Override
			public Object invoke(String actionName, Object[] params, String[] signature) {
				return null;
			}

			@Override
			public MBeanInfo getMBeanInfo() {
				return new MBeanInfo(
					"FakeTomcatGlobalRequestProcessor",
					"Fake Tomcat GRP",
					new MBeanAttributeInfo[0],
					null,
					null,
					null);
			}
		};

		platform.registerMBean(tomcatModelMBean, name);
		try {
			ServerMetricsCollector realJmxCollector = new ServerMetricsCollector(
				new RequestMetricsTracker(), new TomcatRequestRateTracker());

			RequisicoesDTO req = realJmxCollector.collectRequisicoes();

			assertEquals(777L, req.getTotalRequisicoes());
			assertEquals(2L, req.getTotalErros());
			assertEquals(50_000L, req.getBytesEnviados());
			assertEquals(10_000L, req.getBytesRecebidos());
			assertTrue(req.getFonte().contains("Tomcat JMX"));
		}
		finally {
			if (platform.isRegistered(name)) {
				platform.unregisterMBean(name);
			}
		}
	}

	private ServerMetricsDTO criarSnapshotBase() {
		ServerMetricsDTO dto = new ServerMetricsDTO();
		dto.getMemoria().getHeap().setUsoPercent(42.0);
		dto.getMemoria().getFisica().setDisponivel(true);
		dto.getMemoria().getFisica().setUsoPercent(55.0);
		dto.getCpu().setUsoSistemaPercent(25.0);
		dto.getThreads().setDeadlocks(0);

		DiscoDTO disco = new DiscoDTO();
		disco.setCaminho("/");
		disco.setUsoPercent(50.0);
		dto.setDiscos(List.of(disco));
		return dto;
	}

}
