package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.DiscoDTO;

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
