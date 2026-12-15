package monitoramento.servidor.service;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.LongAdder;

/**
 * Rastreador thread-safe e livre de condição de corrida para contabilizar
 * requisições HTTP recebidas pelo servidor em janela deslizante de 60 segundos
 * (req/s, req/min, em andamento, erros 4xx/5xx e tempo médio de resposta).
 */
public class RequestMetricsTracker {

	private static final int WINDOW_SECONDS = 60;
	private static final int RECENT_RPS_SECONDS = 10;

	private static final RequestMetricsTracker _INSTANCE = new RequestMetricsTracker();

	private final LongAdder _totalRequisicoes = new LongAdder();
	private final LongAdder _totalErros = new LongAdder();
	private final LongAdder _tempoTotalRespostaMs = new LongAdder();
	private final AtomicInteger _emAndamento = new AtomicInteger(0);

	private final AtomicReferenceArray<Bucket> _buckets = new AtomicReferenceArray<>(WINDOW_SECONDS);

	private volatile long _picoRequisicoesPorSegundo = 0L;

	public static RequestMetricsTracker getInstance() {
		return _INSTANCE;
	}

	public RequestMetricsTracker() {
	}

	public void onRequestStart() {
		_emAndamento.incrementAndGet();
	}

	public void onRequestEnd(long durationMs, int httpStatus) {
		onRequestEndAt(durationMs, httpStatus, System.currentTimeMillis());
	}

	public void onRequestEndAt(long durationMs, int httpStatus, long nowEpochMs) {
		_emAndamento.updateAndGet(current -> Math.max(0, current - 1));
		_totalRequisicoes.increment();
		_tempoTotalRespostaMs.add(Math.max(0L, durationMs));

		if (httpStatus >= 400) {
			_totalErros.increment();
		}

		long epochSecond = nowEpochMs / 1000L;
		int idx = (int) Math.floorMod(epochSecond, WINDOW_SECONDS);

		Bucket bucket = _buckets.updateAndGet(
			idx,
			existing -> (existing != null && existing.epochSecond == epochSecond)
				? existing
				: new Bucket(epochSecond));

		bucket.count.increment();

		long rpsAtual = computeRpsWindow(epochSecond, RECENT_RPS_SECONDS);
		if (rpsAtual > _picoRequisicoesPorSegundo) {
			_picoRequisicoesPorSegundo = rpsAtual;
		}
	}

	public Snapshot snapshot() {
		return snapshotAt(System.currentTimeMillis());
	}

	public Snapshot snapshotAt(long nowEpochMs) {
		long currentEpochSecond = nowEpochMs / 1000L;

		long lastMinute = sumWindow(currentEpochSecond, WINDOW_SECONDS);
		long rps = computeRpsWindow(currentEpochSecond, RECENT_RPS_SECONDS);
		if (rps > _picoRequisicoesPorSegundo) {
			_picoRequisicoesPorSegundo = rps;
		}

		long total = _totalRequisicoes.sum();
		long totalErrors = _totalErros.sum();
		long totalDuration = _tempoTotalRespostaMs.sum();
		double avgMs = total > 0 ? round2((double) totalDuration / (double) total) : 0.0;

		return new Snapshot(
			total,
			rps,
			lastMinute,
			Math.max(0, _emAndamento.get()),
			_picoRequisicoesPorSegundo,
			totalErrors,
			avgMs);
	}

	public void reset() {
		_totalRequisicoes.reset();
		_totalErros.reset();
		_tempoTotalRespostaMs.reset();
		_emAndamento.set(0);
		_picoRequisicoesPorSegundo = 0L;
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
