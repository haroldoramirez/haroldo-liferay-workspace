package monitoramento.servidor.service;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.LongAdder;

/**
 * Rastreador thread-safe e livre de condição de corrida para contabilizar
 * requisições HTTP recebidas pelo servidor em janela deslizante de 60 segundos
 * (req/s, req/min, em andamento, erros 4xx/5xx e tempo médio de resposta).
 */
public class RequestMetricsTracker {

	private static final int WINDOW_SECONDS = 60;
	private static final int RECENT_RPS_SECONDS = 5;
	private static final long MIN_POLL_DELTA_MS = 250L;

	private static final RequestMetricsTracker _INSTANCE = new RequestMetricsTracker();

	private final LongAdder _totalRequisicoes = new LongAdder();
	private final LongAdder _requisicoesConcluidas = new LongAdder();
	private final LongAdder _totalErros = new LongAdder();
	private final LongAdder _tempoTotalRespostaMs = new LongAdder();
	private final AtomicInteger _emAndamento = new AtomicInteger(0);
	private final AtomicLong _picoRequisicoesPorSegundo = new AtomicLong(0L);

	private final AtomicReferenceArray<Bucket> _buckets = new AtomicReferenceArray<>(WINDOW_SECONDS);

	private final Object _pollLock = new Object();
	private long _lastSnapshotEpochMs = -1L;
	private long _lastSnapshotTotalRequisicoes = 0L;
	private long _lastPollDeltaRps = 0L;

	public static RequestMetricsTracker getInstance() {
		return _INSTANCE;
	}

	public RequestMetricsTracker() {
	}

	public void onRequestStart() {
		onRequestStartAt(System.currentTimeMillis());
	}

	public void onRequestStartAt(long nowEpochMs) {
		_emAndamento.incrementAndGet();
		_totalRequisicoes.increment();

		long epochSecond = nowEpochMs / 1000L;
		int idx = (int) Math.floorMod(epochSecond, WINDOW_SECONDS);

		Bucket bucket = _buckets.updateAndGet(
			idx,
			existing -> (existing != null && existing.epochSecond == epochSecond)
				? existing
				: new Bucket(epochSecond));

		bucket.count.increment();

		long rpsAtual = computeRpsWindow(epochSecond, RECENT_RPS_SECONDS);
		_picoRequisicoesPorSegundo.accumulateAndGet(rpsAtual, Math::max);
	}

	public void onRequestEnd(long durationMs, int httpStatus) {
		_emAndamento.updateAndGet(current -> Math.max(0, current - 1));
		_requisicoesConcluidas.increment();
		_tempoTotalRespostaMs.add(Math.max(0L, durationMs));

		if (httpStatus >= 400) {
			_totalErros.increment();
		}
	}

	public Snapshot snapshot() {
		return snapshotAt(System.currentTimeMillis());
	}

	public Snapshot snapshotAt(long nowEpochMs) {
		long currentEpochSecond = nowEpochMs / 1000L;

		long total = _totalRequisicoes.sum();
		long lastMinute = sumWindow(currentEpochSecond, WINDOW_SECONDS);
		long recentRps = computeRpsWindow(currentEpochSecond, RECENT_RPS_SECONDS);
		long pollDeltaRps = computePollIntervalRps(nowEpochMs, total);
		long rps = Math.max(recentRps, pollDeltaRps);
		long pico = _picoRequisicoesPorSegundo.accumulateAndGet(rps, Math::max);

		long concluidas = _requisicoesConcluidas.sum();
		long totalErrors = _totalErros.sum();
		long totalDuration = _tempoTotalRespostaMs.sum();
		double avgMs = concluidas > 0L ? round2((double) totalDuration / (double) concluidas) : 0.0;

		return new Snapshot(
			total,
			rps,
			lastMinute,
			Math.max(0, _emAndamento.get()),
			pico,
			totalErrors,
			avgMs);
	}

	private long computePollIntervalRps(long nowEpochMs, long currentTotal) {
		synchronized (_pollLock) {
			if (_lastSnapshotEpochMs < 0L) {
				_lastSnapshotEpochMs = nowEpochMs;
				_lastSnapshotTotalRequisicoes = currentTotal;
				_lastPollDeltaRps = 0L;
				return 0L;
			}

			long elapsedMs = nowEpochMs - _lastSnapshotEpochMs;
			if (elapsedMs < MIN_POLL_DELTA_MS) {
				return _lastPollDeltaRps;
			}

			long deltaReq = Math.max(0L, currentTotal - _lastSnapshotTotalRequisicoes);
			long deltaRps = deltaReq <= 0L
				? 0L
				: Math.max(1L, Math.round((deltaReq * 1000.0) / (double) elapsedMs));

			_lastSnapshotEpochMs = nowEpochMs;
			_lastSnapshotTotalRequisicoes = currentTotal;
			_lastPollDeltaRps = deltaRps;
			return deltaRps;
		}
	}

	public void reset() {
		_totalRequisicoes.reset();
		_requisicoesConcluidas.reset();
		_totalErros.reset();
		_tempoTotalRespostaMs.reset();
		_emAndamento.set(0);
		_picoRequisicoesPorSegundo.set(0L);
		synchronized (_pollLock) {
			_lastSnapshotEpochMs = -1L;
			_lastSnapshotTotalRequisicoes = 0L;
			_lastPollDeltaRps = 0L;
		}
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			_buckets.set(i, null);
		}
	}

	private long computeRpsWindow(long currentEpochSecond, int seconds) {
		long count = sumWindow(currentEpochSecond, seconds);
		if (count <= 0L) {
			return 0L;
		}
		return Math.max(1L, Math.round((double) count / (double) seconds));
	}

	private long sumWindow(long currentEpochSecond, int seconds) {
		long minSecond = currentEpochSecond - seconds + 1L;
		long sum = 0L;
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			Bucket bucket = _buckets.get(i);
			if (bucket != null && bucket.epochSecond >= minSecond && bucket.epochSecond <= currentEpochSecond) {
				sum += bucket.count.sum();
			}
		}
		return sum;
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private static final class Bucket {

		final long epochSecond;
		final LongAdder count = new LongAdder();

		Bucket(long epochSecond) {
			this.epochSecond = epochSecond;
		}

	}

	public static final class Snapshot {

		private final long totalRequisicoes;
		private final long requisicoesPorSegundo;
		private final long requisicoesUltimoMinuto;
		private final int emAndamento;
		private final long picoRequisicoesPorSegundo;
		private final long totalErros;
		private final double tempoMedioRespostaMs;

		public Snapshot(
			long totalRequisicoes,
			long requisicoesPorSegundo,
			long requisicoesUltimoMinuto,
			int emAndamento,
			long picoRequisicoesPorSegundo,
			long totalErros,
			double tempoMedioRespostaMs) {

			this.totalRequisicoes = totalRequisicoes;
			this.requisicoesPorSegundo = requisicoesPorSegundo;
			this.requisicoesUltimoMinuto = requisicoesUltimoMinuto;
			this.emAndamento = emAndamento;
			this.picoRequisicoesPorSegundo = picoRequisicoesPorSegundo;
			this.totalErros = totalErros;
			this.tempoMedioRespostaMs = tempoMedioRespostaMs;
		}

		public long getTotalRequisicoes() {
			return totalRequisicoes;
		}

		public long getRequisicoesPorSegundo() {
			return requisicoesPorSegundo;
		}

		public long getRequisicoesUltimoMinuto() {
			return requisicoesUltimoMinuto;
		}

		public int getEmAndamento() {
			return emAndamento;
		}

		public long getPicoRequisicoesPorSegundo() {
			return picoRequisicoesPorSegundo;
		}

		public long getTotalErros() {
			return totalErros;
		}

		public double getTempoMedioRespostaMs() {
			return tempoMedioRespostaMs;
		}

	}

}
