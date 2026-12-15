package monitoramento.servidor.service;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Calcula taxas em tempo real (req/s, req/min, pico e tempo médio recente) a
 * partir das amostras acumuladas expostas pelo Tomcat JMX
 * (Catalina:type=GlobalRequestProcessor), garantindo medições precisas sob
 * carga (ex.: JMeter) mesmo para URLs que não atravessam filtros do portal.
 */
public class TomcatRequestRateTracker {

	private static final long WINDOW_MS = 60_000L;
	private static final long MIN_DELTA_MS = 250L;
	private static final int MAX_SAMPLES = 15;

	private static final TomcatRequestRateTracker _INSTANCE = new TomcatRequestRateTracker();

	private final Deque<Sample> _samples = new ArrayDeque<>();
	private long _peakRps = 0L;
	private long _lastComputedRps = 0L;
	private double _lastComputedAvgMs = 0.0;

	public static TomcatRequestRateTracker getInstance() {
		return _INSTANCE;
	}

	public TomcatRequestRateTracker() {
	}

	public synchronized RateSnapshot recordAndCompute(
		long nowEpochMs, long totalRequests, long totalProcessingTimeMs) {

		Sample current = new Sample(nowEpochMs, Math.max(0L, totalRequests), Math.max(0L, totalProcessingTimeMs));

		Sample previous = _samples.peekLast();
		long rps = _lastComputedRps;
		double avgMs = _lastComputedAvgMs;

		if (previous != null) {
			long elapsedMs = current.timestampMs - previous.timestampMs;
			if (elapsedMs >= MIN_DELTA_MS) {
				long deltaReq = Math.max(0L, current.totalRequests - previous.totalRequests);
				long deltaProc = Math.max(0L, current.totalProcessingTimeMs - previous.totalProcessingTimeMs);

				rps = deltaReq <= 0L
					? 0L
					: Math.max(1L, Math.round((deltaReq * 1000.0) / (double) elapsedMs));
				if (deltaReq > 0L) {
					avgMs = round2((double) deltaProc / (double) deltaReq);
				}
				else if (totalRequests > 0L && avgMs == 0.0) {
					avgMs = round2((double) totalProcessingTimeMs / (double) totalRequests);
				}

				_lastComputedRps = rps;
				_lastComputedAvgMs = avgMs;
				_samples.addLast(current);
			}
		}
		else {
			rps = 0L;
			avgMs = totalRequests > 0L
				? round2((double) totalProcessingTimeMs / (double) totalRequests)
				: 0.0;
			_lastComputedRps = rps;
			_lastComputedAvgMs = avgMs;
			_samples.addLast(current);
		}

		long cutoff = nowEpochMs - WINDOW_MS;
		while (_samples.size() > 1 && _samples.peekFirst().timestampMs < cutoff) {
			Sample first = _samples.pollFirst();
			if (_samples.peekFirst() != null && _samples.peekFirst().timestampMs > cutoff) {
				// Mantém uma amostra imediatamente anterior à janela como âncora se necessário
				if (nowEpochMs - first.timestampMs <= WINDOW_MS + 15_000L) {
					_samples.addFirst(first);
					break;
				}
			}
		}

		while (_samples.size() > MAX_SAMPLES) {
			_samples.pollFirst();
		}

		Sample oldest = _samples.peekFirst();
		long lastMinute = oldest != null
			? Math.max(0L, current.totalRequests - oldest.totalRequests)
			: 0L;

		if (rps > _peakRps) {
			_peakRps = rps;
		}

		return new RateSnapshot(rps, lastMinute, _peakRps, avgMs);
	}

	public synchronized void reset() {
		_samples.clear();
		_peakRps = 0L;
		_lastComputedRps = 0L;
		_lastComputedAvgMs = 0.0;
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private static final class Sample {

		final long timestampMs;
		final long totalRequests;
		final long totalProcessingTimeMs;

		Sample(long timestampMs, long totalRequests, long totalProcessingTimeMs) {
			this.timestampMs = timestampMs;
			this.totalRequests = totalRequests;
			this.totalProcessingTimeMs = totalProcessingTimeMs;
		}

	}

	public static final class RateSnapshot {

		private final long requisicoesPorSegundo;
		private final long requisicoesUltimoMinuto;
		private final long picoRequisicoesPorSegundo;
		private final double tempoMedioRespostaMs;

		public RateSnapshot(
			long requisicoesPorSegundo,
			long requisicoesUltimoMinuto,
			long picoRequisicoesPorSegundo,
			double tempoMedioRespostaMs) {

			this.requisicoesPorSegundo = requisicoesPorSegundo;
			this.requisicoesUltimoMinuto = requisicoesUltimoMinuto;
			this.picoRequisicoesPorSegundo = picoRequisicoesPorSegundo;
			this.tempoMedioRespostaMs = tempoMedioRespostaMs;
		}

		public long getRequisicoesPorSegundo() {
			return requisicoesPorSegundo;
		}

		public long getRequisicoesUltimoMinuto() {
			return requisicoesUltimoMinuto;
		}

		public long getPicoRequisicoesPorSegundo() {
			return picoRequisicoesPorSegundo;
		}

		public double getTempoMedioRespostaMs() {
			return tempoMedioRespostaMs;
		}

	}

}
