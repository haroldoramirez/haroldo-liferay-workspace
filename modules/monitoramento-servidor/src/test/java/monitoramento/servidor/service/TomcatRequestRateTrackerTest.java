package monitoramento.servidor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import monitoramento.servidor.service.TomcatRequestRateTracker.RateSnapshot;

import org.junit.jupiter.api.Test;

class TomcatRequestRateTrackerTest {

	@Test
	void deveCalcularRpsInteiroDeltaReqMinEPicoEmColetasSequenciais() {
		TomcatRequestRateTracker tracker = new TomcatRequestRateTracker();
		long t0 = 1_797_250_000_000L;

		RateSnapshot s1 = tracker.recordAndCompute(t0, 500L, 10_000L);
		assertEquals(0L, s1.getRequisicoesPorSegundo());
		assertEquals(0L, s1.getRequisicoesUltimoMinuto());
		assertEquals(20.0, s1.getTempoMedioRespostaMs());

		// 5 segundos depois: +3 requisições (0.6 -> arredonda para inteiro 1 req/s)
		RateSnapshot s2 = tracker.recordAndCompute(t0 + 5_000L, 503L, 10_150L);
		assertEquals(1L, s2.getRequisicoesPorSegundo());
		assertEquals(3L, s2.getRequisicoesUltimoMinuto());
		assertEquals(1L, s2.getPicoRequisicoesPorSegundo());
		assertEquals(50.0, s2.getTempoMedioRespostaMs());

		// Mais 5 segundos depois: +5000 requisições (1000 req/s)
		RateSnapshot s3 = tracker.recordAndCompute(t0 + 10_000L, 5503L, 160_150L);
		assertEquals(1000L, s3.getRequisicoesPorSegundo());
		assertEquals(5003L, s3.getRequisicoesUltimoMinuto());
		assertEquals(1000L, s3.getPicoRequisicoesPorSegundo());
		assertEquals(30.0, s3.getTempoMedioRespostaMs());

		// JMeter parou: +0 requisições nos próximos 5 segundos
		RateSnapshot s4 = tracker.recordAndCompute(t0 + 15_000L, 5503L, 160_150L);
		assertEquals(0L, s4.getRequisicoesPorSegundo());
		assertEquals(5003L, s4.getRequisicoesUltimoMinuto());
		assertEquals(1000L, s4.getPicoRequisicoesPorSegundo());
	}

}
