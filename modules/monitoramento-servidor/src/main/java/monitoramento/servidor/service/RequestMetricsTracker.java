package monitoramento.servidor.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.LongAdder;

/**
 * Rastreador thread-safe e livre de condição de corrida para contabilizar
 * requisições HTTP recebidas pelo servidor em janela deslizante de 60 segundos
 * (req/s, req/min, em andamento, erros 4xx/5xx, lista dos últimos erros e tempo
 * médio de resposta).
 */
public class RequestMetricsTracker {

	public static final int MAX_RECENT_ERRORS = 50;

	private static final int WINDOW_SECONDS = 60;
	private static final int RECENT_RPS_SECONDS = 5;
	private static final long MIN_POLL_DELTA_MS = 250L;
	private static final int MAX_URI_LENGTH = 240;
	private static final int MAX_MESSAGE_LENGTH = 200;

	private static final RequestMetricsTracker _INSTANCE = new RequestMetricsTracker();

	private final LongAdder _totalRequisicoes = new LongAdder();
	private final LongAdder _requisicoesConcluidas = new LongAdder();
	private final LongAdder _totalErros = new LongAdder();
	private final LongAdder _totalErros4xx = new LongAdder();
	private final LongAdder _totalErros5xx = new LongAdder();
	private final LongAdder _tempoTotalRespostaMs = new LongAdder();
	private final AtomicInteger _emAndamento = new AtomicInteger(0);
	private final AtomicLong _picoRequisicoesPorSegundo = new AtomicLong(0L);

	private final AtomicReferenceArray<Bucket> _buckets = new AtomicReferenceArray<>(WINDOW_SECONDS);
	private final ConcurrentLinkedDeque<HttpErrorEntry> _ultimosErros = new ConcurrentLinkedDeque<>();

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
		onRequestEndAt(durationMs, httpStatus, "", "", "", System.currentTimeMillis());
	}

	public void onRequestEnd(
		long durationMs, int httpStatus, String method, String uri, String errorMessage) {

		onRequestEndAt(durationMs, httpStatus, method, uri, errorMessage, System.currentTimeMillis());
	}

	public void onRequestEndAt(
		long durationMs,
		int httpStatus,
		String method,
		String uri,
		String errorMessage,
		long nowEpochMs) {

		long safeDuration = Math.max(0L, durationMs);
		_emAndamento.updateAndGet(current -> Math.max(0, current - 1));
		_requisicoesConcluidas.increment();
		_tempoTotalRespostaMs.add(safeDuration);

		if (httpStatus >= 400) {
			_totalErros.increment();
			if (httpStatus >= 500) {
				_totalErros5xx.increment();
			}
			else {
				_totalErros4xx.increment();
			}

			recordRecentError(nowEpochMs, httpStatus, method, uri, safeDuration, errorMessage);
		}
	}

	public void recordErrorOnly(
		long durationMs, int httpStatus, String method, String uri, String errorMessage) {

		recordErrorOnlyAt(
			durationMs, httpStatus, method, uri, errorMessage, System.currentTimeMillis());
	}

	public void recordErrorOnlyAt(
		long durationMs,
		int httpStatus,
		String method,
		String uri,
		String errorMessage,
		long nowEpochMs) {

		if (httpStatus < 400) {
			return;
		}

		_totalErros.increment();
		if (httpStatus >= 500) {
			_totalErros5xx.increment();
		}
		else {
			_totalErros4xx.increment();
		}

		recordRecentError(nowEpochMs, httpStatus, method, uri, Math.max(0L, durationMs), errorMessage);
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
		long totalErrors4xx = _totalErros4xx.sum();
		long totalErrors5xx = _totalErros5xx.sum();
		long totalDuration = _tempoTotalRespostaMs.sum();
		double avgMs = concluidas > 0L ? round2((double) totalDuration / (double) concluidas) : 0.0;

		List<HttpErrorEntry> recentErrors = copyRecentErrors();

		return new Snapshot(
			total,
			rps,
			lastMinute,
			Math.max(0, _emAndamento.get()),
			pico,
			totalErrors,
			totalErrors4xx,
			totalErrors5xx,
			avgMs,
			recentErrors);
	}

	public void reset() {
		_totalRequisicoes.reset();
		_requisicoesConcluidas.reset();
		_totalErros.reset();
		_totalErros4xx.reset();
		_totalErros5xx.reset();
		_tempoTotalRespostaMs.reset();
		_emAndamento.set(0);
		_picoRequisicoesPorSegundo.set(0L);
		_ultimosErros.clear();
		synchronized (_pollLock) {
			_lastSnapshotEpochMs = -1L;
			_lastSnapshotTotalRequisicoes = 0L;
			_lastPollDeltaRps = 0L;
		}
		for (int i = 0; i < WINDOW_SECONDS; i++) {
			_buckets.set(i, null);
		}
	}

	private void recordRecentError(
		long nowEpochMs,
		int httpStatus,
		String method,
		String uri,
		long durationMs,
		String errorMessage) {

		String safeMethod = sanitizeMethod(method);
		String safeUri = sanitizeUri(uri);
		String safeMessage = sanitizeMessage(errorMessage, httpStatus);
		String isoTimestamp = Instant.ofEpochMilli(nowEpochMs).toString();

		_ultimosErros.addFirst(
			new HttpErrorEntry(
				isoTimestamp,
				nowEpochMs,
				httpStatus,
				safeMethod,
				safeUri,
				durationMs,
				safeMessage));

		while (_ultimosErros.size() > MAX_RECENT_ERRORS) {
			_ultimosErros.pollLast();
		}
	}

	private List<HttpErrorEntry> copyRecentErrors() {
		List<HttpErrorEntry> copy = new ArrayList<>(MAX_RECENT_ERRORS);
		for (HttpErrorEntry entry : _ultimosErros) {
			copy.add(entry);
			if (copy.size() >= MAX_RECENT_ERRORS) {
				break;
			}
		}
		return Collections.unmodifiableList(copy);
	}

	private static String sanitizeMethod(String method) {
		if (method == null || method.trim().isEmpty()) {
			return "HTTP";
		}
		String upper = method.trim().toUpperCase();
		return upper.length() > 16 ? upper.substring(0, 16) : upper;
	}

	private static String sanitizeUri(String uri) {
		if (uri == null || uri.trim().isEmpty()) {
			return "/";
		}
		String trimmed = uri.trim();
		int queryIdx = trimmed.indexOf('?');
		if (queryIdx >= 0) {
			trimmed = trimmed.substring(0, queryIdx);
		}
		return trimmed.length() > MAX_URI_LENGTH
			? trimmed.substring(0, MAX_URI_LENGTH) + "..."
			: trimmed;
	}

	private static String sanitizeMessage(String message, int httpStatus) {
		if (message != null && !message.trim().isEmpty()) {
			String cleaned = message.trim().replaceAll("\\s+", " ");
			return cleaned.length() > MAX_MESSAGE_LENGTH
				? cleaned.substring(0, MAX_MESSAGE_LENGTH) + "..."
				: cleaned;
		}
		return defaultReasonPhrase(httpStatus);
	}

	private static String defaultReasonPhrase(int status) {
		switch (status) {
			case 400:
				return "Bad Request";
			case 401:
				return "Unauthorized";
			case 403:
				return "Forbidden";
			case 404:
				return "Not Found";
			case 405:
				return "Method Not Allowed";
			case 408:
				return "Request Timeout";
			case 409:
				return "Conflict";
			case 413:
				return "Payload Too Large";
			case 415:
				return "Unsupported Media Type";
			case 429:
				return "Too Many Requests";
			case 500:
				return "Internal Server Error";
			case 502:
				return "Bad Gateway";
			case 503:
				return "Service Unavailable";
			case 504:
				return "Gateway Timeout";
			default:
				return status >= 500 ? "Erro Interno do Servidor (5xx)" : "Erro na Requisição (4xx)";
		}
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

	public static final class HttpErrorEntry {

		private final String ocorridoEm;
		private final long ocorridoEmEpochMs;
		private final int status;
		private final String metodo;
		private final String uri;
		private final long duracaoMs;
		private final String mensagem;

		public HttpErrorEntry(
			String ocorridoEm,
			long ocorridoEmEpochMs,
			int status,
			String metodo,
			String uri,
			long duracaoMs,
			String mensagem) {

			this.ocorridoEm = ocorridoEm != null ? ocorridoEm : "";
			this.ocorridoEmEpochMs = ocorridoEmEpochMs;
			this.status = status;
			this.metodo = metodo != null ? metodo : "HTTP";
			this.uri = uri != null ? uri : "/";
			this.duracaoMs = Math.max(0L, duracaoMs);
			this.mensagem = mensagem != null ? mensagem : "";
		}

		public String getOcorridoEm() {
			return ocorridoEm;
		}

		public long getOcorridoEmEpochMs() {
			return ocorridoEmEpochMs;
		}

		public int getStatus() {
			return status;
		}

		public String getMetodo() {
			return metodo;
		}

		public String getUri() {
			return uri;
		}

		public long getDuracaoMs() {
			return duracaoMs;
		}

		public String getMensagem() {
			return mensagem;
		}

	}

	public static final class Snapshot {

		private final long totalRequisicoes;
		private final long requisicoesPorSegundo;
		private final long requisicoesUltimoMinuto;
		private final int emAndamento;
		private final long picoRequisicoesPorSegundo;
		private final long totalErros;
		private final long totalErros4xx;
		private final long totalErros5xx;
		private final double tempoMedioRespostaMs;
		private final List<HttpErrorEntry> ultimosErros;

		public Snapshot(
			long totalRequisicoes,
			long requisicoesPorSegundo,
			long requisicoesUltimoMinuto,
			int emAndamento,
			long picoRequisicoesPorSegundo,
			long totalErros,
			long totalErros4xx,
			long totalErros5xx,
			double tempoMedioRespostaMs,
			List<HttpErrorEntry> ultimosErros) {

			this.totalRequisicoes = totalRequisicoes;
			this.requisicoesPorSegundo = requisicoesPorSegundo;
			this.requisicoesUltimoMinuto = requisicoesUltimoMinuto;
			this.emAndamento = emAndamento;
			this.picoRequisicoesPorSegundo = picoRequisicoesPorSegundo;
			this.totalErros = totalErros;
			this.totalErros4xx = totalErros4xx;
			this.totalErros5xx = totalErros5xx;
			this.tempoMedioRespostaMs = tempoMedioRespostaMs;
			this.ultimosErros = ultimosErros != null
				? Collections.unmodifiableList(ultimosErros)
				: Collections.emptyList();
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

		public long getTotalErros4xx() {
			return totalErros4xx;
		}

		public long getTotalErros5xx() {
			return totalErros5xx;
		}

		public double getTempoMedioRespostaMs() {
			return tempoMedioRespostaMs;
		}

		public List<HttpErrorEntry> getUltimosErros() {
			return ultimosErros;
		}

	}

}
