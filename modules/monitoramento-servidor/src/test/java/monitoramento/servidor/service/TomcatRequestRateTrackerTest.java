package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import monitoramento.servidor.service.TomcatRequestRateTracker.RateSnapshot;

import org.junit.jupiter.api.Test;

class TomcatRequestRateTrackerTest {

	@Test
	void deveCalcularRpsDeltaReqMinEPicoEmColetasSequenciais() {
		TomcatRequestRateTracker tracker = new TomcatRequestRateTracker();
		long t0 = 1_797_250_000_000L;

		RateSnapshot s1 = tracker.recordAndCompute(t0, 500L, 10_000L);
		assertEquals(0.0, s1.getRequisicoesPorSegundo());
		assertEquals(0L, s1.getRequisicoesUltimoMinuto());
		assertEquals(20.0, s1.getTempoMedioRespostaMs());

		// 5 segundos depois: +250 requisições (50 req/s) e +12.500 ms (50 ms/req)
		RateSnapshot s2 = tracker.recordAndCompute(t0 + 5_000L, 750L, 22_500L);
		assertEquals(50.0, s2.getRequisicoesPorSegundo());
		assertEquals(250L, s2.getRequisicoesUltimoMinuto());
		assertEquals(50.0, s2.getPicoRequisicoesPorSegundo());
		assertEquals(50.0, s2.getTempoMedioRespostaMs());

		// Mais 5 segundos depois: +500 requisições (100 req/s)
		RateSnapshot s3 = tracker.recordAndCompute(t0 + 10_000L, 1250L, 37_500L);
		assertEquals(100.0, s3.getRequisicoesPorSegundo());
		assertEquals(750L, s3.getRequisicoesUltimoMinuto());
		assertEquals(100.0, s3.getPicoRequisicoesPorSegundo());
		assertEquals(30.0, s3.getTempoMedioRespostaMs());

		// JMeter parou: +0 requisições nos próximos 5 segundos
		RateSnapshot s4 = tracker.recordAndCompute(t0 + 15_000L, 1250L, 37_500L);
		assertEquals(0.0, s4.getRequisicoesPorSegundo());
		assertEquals(750L, s4.getRequisicoesUltimoMinuto());
		assertEquals(100.0, s4.getPicoRequisicoesPorSegundo());
	}

}
