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
			tracker.onRequestStartAt(baseMs + i * 1000L);
			tracker.onRequestEnd(40L, 200);
		}
		tracker.onRequestStartAt(baseMs + 5000L);
		tracker.onRequestEnd(100L, 500);

		// 1 requisição ainda em andamento (já contabilizada como recebida na chegada)
		tracker.onRequestStartAt(baseMs + 5000L);

		RequestMetricsTracker.Snapshot snap = tracker.snapshotAt(baseMs + 5000L);

		assertEquals(7L, snap.getTotalRequisicoes());
		assertEquals(1L, snap.getTotalErros());
		assertEquals(1, snap.getEmAndamento());
		assertEquals(7L, snap.getRequisicoesUltimoMinuto());
		assertEquals(1L, snap.getRequisicoesPorSegundo());
		assertEquals(50.0, snap.getTempoMedioRespostaMs());
		assertTrue(snap.getPicoRequisicoesPorSegundo() >= 1L);
	}

	@Test
	void deveRefletirCargaJMeterDe100ReqPorSegundoEmJanelaDe5Segundos() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long baseMs = 1_797_250_000_000L;

		for (int sec = 0; sec < 5; sec++) {
			for (int i = 0; i < 100; i++) {
				tracker.onRequestStartAt(baseMs + sec * 1000L);
				tracker.onRequestEnd(15L, 200);
			}
		}

		RequestMetricsTracker.Snapshot snap = tracker.snapshotAt(baseMs + 4000L);

		assertEquals(500L, snap.getTotalRequisicoes());
		assertEquals(500L, snap.getRequisicoesUltimoMinuto());
		assertEquals(100L, snap.getRequisicoesPorSegundo());
		assertEquals(100L, snap.getPicoRequisicoesPorSegundo());
		assertEquals(0, snap.getEmAndamento());
		assertEquals(15.0, snap.getTempoMedioRespostaMs());
	}

	@Test
	void deveExpirarAmostrasAntigasDaJanelaDe60Segundos() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long baseMs = 1_797_250_000_000L;

		tracker.onRequestStartAt(baseMs);
		tracker.onRequestEnd(25L, 200);

		RequestMetricsTracker.Snapshot depoisDeDoisMinutos =
			tracker.snapshotAt(baseMs + 120_000L);

		assertEquals(1L, depoisDeDoisMinutos.getTotalRequisicoes());
		assertEquals(0L, depoisDeDoisMinutos.getRequisicoesUltimoMinuto());
		assertEquals(0L, depoisDeDoisMinutos.getRequisicoesPorSegundo());
	}

	@Test
	void deveCapturarRajadaJMeterMesmoQuandoPollingDemoraMaisDe5Segundos() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long t0 = 1_797_250_000_000L;

		// Coleta inicial sem carga
		assertEquals(0L, tracker.snapshotAt(t0).getRequisicoesPorSegundo());

		// Rajada de 400 requisições entre t0+1s e t0+2s
		for (int i = 0; i < 400; i++) {
			tracker.onRequestStartAt(t0 + 1_500L);
			tracker.onRequestEnd(12L, 200);
		}

		// Próxima coleta só chega em t0+8s (ex.: 12 nós offline causando atraso)
		RequestMetricsTracker.Snapshot coleta2 = tracker.snapshotAt(t0 + 8_000L);
		assertEquals(400L, coleta2.getTotalRequisicoes());
		assertEquals(50L, coleta2.getRequisicoesPorSegundo());

		// Sem novas requisições na coleta seguinte (t0+16s), taxa volta a 0
		RequestMetricsTracker.Snapshot coleta3 = tracker.snapshotAt(t0 + 16_000L);
		assertEquals(0L, coleta3.getRequisicoesPorSegundo());
	}

	@Test
	void deveArmazenarUltimosErros4xxE5xxComLimiteEOrdemMaisRecentePrimeiro() {
		RequestMetricsTracker tracker = new RequestMetricsTracker();
		long t0 = 1_797_250_000_000L;

		for (int i = 1; i <= 60; i++) {
			int status = (i % 2 == 0) ? 500 : 404;
			tracker.onRequestStartAt(t0 + i * 100L);
			tracker.onRequestEndAt(
				25L,
				status,
				"GET",
				"/web/guest/pagina-" + i + "?token=segredo",
				status == 500 ? "IllegalStateException: Falha #" + i : "",
				t0 + i * 100L);
		}

		RequestMetricsTracker.Snapshot snap = tracker.snapshotAt(t0 + 7000L);

		assertEquals(60L, snap.getTotalErros());
		assertEquals(30L, snap.getTotalErros4xx());
		assertEquals(30L, snap.getTotalErros5xx());
		assertEquals(RequestMetricsTracker.MAX_RECENT_ERRORS, snap.getUltimosErros().size());

		RequestMetricsTracker.HttpErrorEntry maisRecente = snap.getUltimosErros().get(0);
		assertEquals(500, maisRecente.getStatus());
		assertEquals("GET", maisRecente.getMetodo());
		assertEquals("/web/guest/pagina-60", maisRecente.getUri());
		assertEquals("IllegalStateException: Falha #60", maisRecente.getMensagem());

		RequestMetricsTracker.HttpErrorEntry anterior = snap.getUltimosErros().get(1);
		assertEquals(404, anterior.getStatus());
		assertEquals("/web/guest/pagina-59", anterior.getUri());
		assertEquals("Not Found", anterior.getMensagem());
	}

}
