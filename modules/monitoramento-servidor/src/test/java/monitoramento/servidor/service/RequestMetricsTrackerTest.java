package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RequestMetricsTrackerTest {

	@Test
	void deveContabilizarRequisicoesJanelaDeslizanteErrosETempoMedio() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long baseMs = 1_797_250_000_000L;

		for (int i = 0; i < 5; i++) {
			tracker.onRequestStart();
			tracker.onRequestEndAt(40L, 200, baseMs + i * 1000L);
		}
		tracker.onRequestStart();
		tracker.onRequestEndAt(100L, 500, baseMs + 5000L);

		tracker.onRequestStart(); // 1 requisição ainda em andamento

		RequestMetricsTracker.Snapshot snap = tracker.snapshotAt(baseMs + 5000L);

		assertEquals(6L, snap.getTotalRequisicoes());
		assertEquals(1L, snap.getTotalErros());
		assertEquals(1, snap.getEmAndamento());
		assertEquals(6L, snap.getRequisicoesUltimoMinuto());
		assertEquals(0.6, snap.getRequisicoesPorSegundo());
		assertEquals(50.0, snap.getTempoMedioRespostaMs());
		assertTrue(snap.getPicoRequisicoesPorSegundo() >= 0.6);
	}

	@Test
	void deveExpirarAmostrasAntigasDaJanelaDe60Segundos() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long baseMs = 1_797_250_000_000L;

		tracker.onRequestStart();
		tracker.onRequestEndAt(25L, 200, baseMs);

		RequestMetricsTracker.Snapshot depoisDeDoisMinutos =
			tracker.snapshotAt(baseMs + 120_000L);

		assertEquals(1L, depoisDeDoisMinutos.getTotalRequisicoes());
		assertEquals(0L, depoisDeDoisMinutos.getRequisicoesUltimoMinuto());
		assertEquals(0.0, depoisDeDoisMinutos.getRequisicoesPorSegundo());
	}

}
