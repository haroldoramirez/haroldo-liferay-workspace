package monitoramento.servidor.service;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider;
import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider.NodeEndpoint;
import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.dto.ClusterMetricsDTO.NodeSnapshotDTO;
import monitoramento.servidor.dto.ClusterMetricsDTO.ResumoClusterDTO;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * Cliente de fan-out HTTP paralelo para coletar métricas e acionar Garbage
 * Collection em todos os nós Liferay configurados no System Settings.
 */
@Component(immediate = true, service = ClusterHttpMetricsClient.class)
public class ClusterHttpMetricsClient {

	private static final Log _log = LogFactoryUtil.getLog(ClusterHttpMetricsClient.class);
	private static final int MAX_FANOUT_THREADS = 32;

	@Reference
	private MonitoramentoServidorConfigurationProvider _configurationProvider;

	private final ServerMetricsCollector _localCollector;
	private final ExecutorService _executor;
	private final HttpClient _httpClient;

	public ClusterHttpMetricsClient() {
		this(new ServerMetricsCollector(), null);
	}

	protected ClusterHttpMetricsClient(
		ServerMetricsCollector localCollector,
		MonitoramentoServidorConfigurationProvider configurationProvider) {

		_localCollector = localCollector != null ? localCollector : new ServerMetricsCollector();
		_configurationProvider = configurationProvider;
		_executor = createDaemonPool();
		_httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(MonitoramentoServidorConfigurationProvider.DEFAULT_TIMEOUT_MS))
			.build();
	}

	@Deactivate
	protected void deactivate() {
		_executor.shutdownNow();
	}

	public ClusterMetricsDTO collectClusterMetrics(String localServerInfo) {
		Instant now = Instant.now();

		if (_configurationProvider == null || !_configurationProvider.isClusterHttpHabilitado()) {
			return buildSingleLocalCluster(localServerInfo, now);
		}

		List<NodeEndpoint> endpoints = _configurationProvider.getNosConfigurados();
		if (endpoints.isEmpty()) {
			return buildSingleLocalCluster(localServerInfo, now);
		}

		String token = _configurationProvider.getTokenAutenticacao();
		int timeoutMs = _configurationProvider.getTimeoutHttpMs();

		List<CompletableFuture<NodeSnapshotDTO>> futures = new ArrayList<>(endpoints.size());
		long futureGuardTimeoutMs = Math.max(timeoutMs + 1000L, 2000L);
		for (NodeEndpoint endpoint : endpoints) {
			futures.add(
				CompletableFuture.supplyAsync(
						() -> fetchNodeMetrics(endpoint, token, timeoutMs),
						_executor)
					.orTimeout(futureGuardTimeoutMs, TimeUnit.MILLISECONDS)
					.exceptionally(ex -> buildOfflineSnapshot(endpoint, timeoutMs, ex)));
		}

		List<NodeSnapshotDTO> snapshots = new ArrayList<>(endpoints.size());
		for (CompletableFuture<NodeSnapshotDTO> future : futures) {
			try {
				snapshots.add(future.join());
			}
			catch (Exception exception) {
				_log.error("Erro inesperado ao aguardar coleta paralela de nó.", exception);
			}
		}

		return aggregateCluster(true, snapshots, now);
	}

	public GcExecutionResult executeGcOnNode(String targetNodeId, String localServerInfo) {
		if (targetNodeId == null || targetNodeId.trim().isEmpty() || "local".equals(targetNodeId.trim()) ||
			_configurationProvider == null || !_configurationProvider.isClusterHttpHabilitado()) {

			return executeLocalGc(localServerInfo);
		}

		String normalizedId = targetNodeId.trim();
		NodeEndpoint target = findEndpointById(normalizedId);

		if (target == null) {
			return GcExecutionResult.error(
				"Nó '" + normalizedId + "' não encontrado na configuração do cluster.");
		}

		String token = _configurationProvider.getTokenAutenticacao();
		int timeoutMs = Math.max(5000, _configurationProvider.getTimeoutHttpMs());

		try {
			HttpResponseResult httpResult = executeHttpPost(target.getGcEndpointUrl(), token, timeoutMs);
			if (httpResult.statusCode != 200) {
				return GcExecutionResult.error(
					"Nó " + target.getNome() + " respondeu HTTP " + httpResult.statusCode +
						" ao solicitar GC.");
			}

			JSONObject json = JSONFactoryUtil.createJSONObject(httpResult.body);
			if (!json.getBoolean("success")) {
				return GcExecutionResult.error(
					json.getString("message", "Falha ao executar GC no nó " + target.getNome() + "."));
			}

			return GcExecutionResult.success(
				target.getId(),
				target.getNome(),
				json.getString("message", "Solicitação de Garbage Collection concluída no nó " + target.getNome() + "."),
				json.getLong("heapAntesBytes"),
				json.getLong("heapDepoisBytes"),
				json.getLong("memoriaLiberadaBytes"),
				json.getJSONObject("metricas"));
		}
		catch (Exception exception) {
			_log.error("Falha ao solicitar GC remoto no nó " + target.getNome(), exception);
			return GcExecutionResult.error(
				"Erro ao comunicar com o nó " + target.getNome() + ": " + extractShortError(exception));
		}
	}

	protected void requestLocalGc() {
		System.gc();
	}

	protected HttpResponseResult executeHttpGet(String url, String token, int timeoutMs) throws Exception {
		String cacheBustedUrl = url + (url.contains("?") ? "&" : "?") + "_ts=" + System.currentTimeMillis();
		HttpRequest.Builder builder = HttpRequest.newBuilder()
			.uri(URI.create(cacheBustedUrl))
			.timeout(Duration.ofMillis(timeoutMs))
			.header("Accept", "application/json")
			.header("Cache-Control", "no-cache")
			.header(
				MonitoramentoSecurityValidator.HEADER_CLUSTER_CLIENT,
				MonitoramentoSecurityValidator.EXPECTED_CLUSTER_CLIENT)
			.GET();

		if (token != null && !token.isEmpty()) {
			builder.header(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN, token);
		}

		HttpResponse<String> response = _httpClient.send(
			builder.build(), HttpResponse.BodyHandlers.ofString());

		return new HttpResponseResult(response.statusCode(), response.body());
	}

	protected HttpResponseResult executeHttpPost(String url, String token, int timeoutMs) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder()
			.uri(URI.create(url))
			.timeout(Duration.ofMillis(timeoutMs))
			.header("Accept", "application/json")
			.header(
				MonitoramentoSecurityValidator.HEADER_CLUSTER_CLIENT,
				MonitoramentoSecurityValidator.EXPECTED_CLUSTER_CLIENT)
			.POST(HttpRequest.BodyPublishers.noBody());

		if (token != null && !token.isEmpty()) {
			builder.header(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN, token);
		}

		HttpResponse<String> response = _httpClient.send(
			builder.build(), HttpResponse.BodyHandlers.ofString());

		return new HttpResponseResult(response.statusCode(), response.body());
	}

	private GcExecutionResult executeLocalGc(String localServerInfo) {
		long heapAntes = _localCollector.getCurrentHeapUsedBytes();

		requestLocalGc();

		ServerMetricsDTO metrics = _localCollector.collect(localServerInfo);
		long heapDepois = metrics.getMemoria().getHeap().getUsadoBytes();
		long memoriaLiberada = Math.max(0L, heapAntes - heapDepois);

		return GcExecutionResult.success(
			"local",
			metrics.getAmbiente().getHostname(),
			"Solicitação de Garbage Collection concluída.",
			heapAntes,
			heapDepois,
			memoriaLiberada,
			metrics.toJSONObject());
	}

	private NodeEndpoint findEndpointById(String nodeId) {
		for (NodeEndpoint endpoint : _configurationProvider.getNosConfigurados()) {
			if (endpoint.getId().equals(nodeId)) {
				return endpoint;
			}
		}
		return null;
	}

	private ClusterMetricsDTO buildSingleLocalCluster(String localServerInfo, Instant now) {
		long startMs = System.currentTimeMillis();
		ServerMetricsDTO localMetrics = _localCollector.collect(localServerInfo);
		long latency = Math.max(1L, System.currentTimeMillis() - startMs);

		NodeSnapshotDTO localNode = new NodeSnapshotDTO();
		localNode.setId("local");
		localNode.setNome(
			localMetrics.getAmbiente().getHostname().isEmpty()
				? "Servidor Local"
				: localMetrics.getAmbiente().getHostname());
		localNode.setUrl("local");
		localNode.setLocal(true);
		localNode.setOnline(true);
		localNode.setStatusGeral(localMetrics.getStatusGeral());
		localNode.setLatenciaMs(latency);
		localNode.setMetricasJson(localMetrics.toJSONObject());

		return aggregateCluster(false, List.of(localNode), now);
	}

	private NodeSnapshotDTO fetchNodeMetrics(NodeEndpoint endpoint, String token, int timeoutMs) {
		NodeSnapshotDTO node = new NodeSnapshotDTO();
		node.setId(endpoint.getId());
		node.setNome(endpoint.getNome());
		node.setUrl(endpoint.getBaseUrl());
		node.setLocal(false);

		long startNanos = System.nanoTime();
		try {
			HttpResponseResult response = executeHttpGet(
				endpoint.getMetricsEndpointUrl(), token, timeoutMs);

			long latencyMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
			node.setLatenciaMs(latencyMs);

			if (response.statusCode != 200) {
				node.setOnline(false);
				node.setStatusGeral(ClusterMetricsDTO.STATUS_OFFLINE);
				node.setErro("HTTP " + response.statusCode + " ao consultar o nó.");
				return node;
			}

			JSONObject payload = JSONFactoryUtil.createJSONObject(response.body);
			JSONObject metricas = payload.getJSONObject("metricas");

			if (!payload.getBoolean("success") || metricas == null) {
				node.setOnline(false);
				node.setStatusGeral(ClusterMetricsDTO.STATUS_OFFLINE);
				node.setErro(payload.getString("message", "Resposta inválida do nó."));
				return node;
			}

			node.setOnline(true);
			node.setStatusGeral(metricas.getString("statusGeral", ServerMetricsDTO.STATUS_SAUDAVEL));
			node.setMetricasJson(metricas);
			return node;
		}
		catch (Exception exception) {
			long latencyMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
			node.setLatenciaMs(latencyMs);
			node.setOnline(false);
			node.setStatusGeral(ClusterMetricsDTO.STATUS_OFFLINE);
			node.setErro(extractShortError(exception));
			return node;
		}
	}

	protected ClusterMetricsDTO aggregateCluster(
		boolean modoCluster, List<NodeSnapshotDTO> snapshots, Instant now) {

		ClusterMetricsDTO cluster = new ClusterMetricsDTO();
		cluster.setModoCluster(modoCluster);
		cluster.setColetadoEm(now.toString());
		cluster.setColetadoEmEpochMs(now.toEpochMilli());
		cluster.setTotalNos(snapshots.size());
		cluster.setNos(snapshots);

		int online = 0;
		int offline = 0;
		int saudaveis = 0;
		int atencao = 0;
		int criticos = 0;

		double cpuSisSum = 0.0;
		int cpuSisCount = 0;
		double cpuJvmSum = 0.0;
		int cpuJvmCount = 0;

		long heapUsedTotal = 0L;
		long heapMaxTotal = 0L;
		double heapPctSum = 0.0;
		int heapPctCount = 0;

		long ramUsedTotal = 0L;
		long ramTotal = 0L;
		double ramPctSum = 0.0;
		int ramPctCount = 0;

		int threadsTotal = 0;
		int deadlocksTotal = 0;

		long reqTotal = 0L;
		long reqRpsTotal = 0L;
		long reqMinTotal = 0L;
		int reqInFlightTotal = 0;
		long reqErrorsTotal = 0L;
		double reqLatencySum = 0.0;
		int reqLatencyCount = 0;

		for (NodeSnapshotDTO node : snapshots) {
			if (!node.isOnline() || node.getMetricasJson() == null) {
				offline++;
				continue;
			}

			online++;
			String st = node.getStatusGeral();
			if (ServerMetricsDTO.STATUS_CRITICO.equals(st)) {
				criticos++;
			}
			else if (ServerMetricsDTO.STATUS_ATENCAO.equals(st)) {
				atencao++;
			}
			else {
				saudaveis++;
			}

			JSONObject m = node.getMetricasJson();

			JSONObject cpu = m.getJSONObject("cpu");
			if (cpu != null) {
				double sis = cpu.getDouble("usoSistemaPercent", -1.0);
				if (sis >= 0.0) {
					cpuSisSum += sis;
					cpuSisCount++;
				}
				double jvm = cpu.getDouble("usoJvmPercent", -1.0);
				if (jvm >= 0.0) {
					cpuJvmSum += jvm;
					cpuJvmCount++;
				}
			}

			JSONObject mem = m.getJSONObject("memoria");
			if (mem != null) {
				JSONObject heap = mem.getJSONObject("heap");
				if (heap != null) {
					heapUsedTotal += Math.max(0L, heap.getLong("usadoBytes"));
					long max = heap.getLong("maximoBytes");
					if (max > 0L) {
						heapMaxTotal += max;
					}
					heapPctSum += Math.max(0.0, heap.getDouble("usoPercent"));
					heapPctCount++;
				}

				JSONObject ram = mem.getJSONObject("fisica");
				if (ram != null && ram.getBoolean("disponivel")) {
					ramUsedTotal += Math.max(0L, ram.getLong("usadoBytes"));
					ramTotal += Math.max(0L, ram.getLong("totalBytes"));
					ramPctSum += Math.max(0.0, ram.getDouble("usoPercent"));
					ramPctCount++;
				}
			}

			JSONObject threads = m.getJSONObject("threads");
			if (threads != null) {
				threadsTotal += Math.max(0, threads.getInt("ativas"));
				deadlocksTotal += Math.max(0, threads.getInt("deadlocks"));
			}

			JSONObject req = m.getJSONObject("requisicoes");
			if (req != null) {
				reqTotal += Math.max(0L, readJsonLong(req, "totalRequisicoes"));
				reqRpsTotal += Math.max(0L, readJsonLong(req, "requisicoesPorSegundo"));
				reqMinTotal += Math.max(0L, readJsonLong(req, "requisicoesUltimoMinuto"));
				reqInFlightTotal += Math.max(0, (int) readJsonLong(req, "emAndamento"));
				reqErrorsTotal += Math.max(0L, readJsonLong(req, "totalErros"));
				double avgMs = req.getDouble("tempoMedioRespostaMs", 0.0);
				if (avgMs > 0.0) {
					reqLatencySum += avgMs;
					reqLatencyCount++;
				}
			}
		}

		cluster.setNosOnline(online);
		cluster.setNosOffline(offline);
		cluster.setNosSaudaveis(saudaveis);
		cluster.setNosAtencao(atencao);
		cluster.setNosCriticos(criticos);

		if (criticos > 0 || offline > 0) {
			cluster.setStatusGeral(ServerMetricsDTO.STATUS_CRITICO);
		}
		else if (atencao > 0) {
			cluster.setStatusGeral(ServerMetricsDTO.STATUS_ATENCAO);
		}
		else {
			cluster.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		}

		ResumoClusterDTO resumo = new ResumoClusterDTO();
		resumo.setCpuMediaSistemaPercent(cpuSisCount > 0 ? round2(cpuSisSum / cpuSisCount) : -1.0);
		resumo.setCpuMediaJvmPercent(cpuJvmCount > 0 ? round2(cpuJvmSum / cpuJvmCount) : -1.0);
		resumo.setHeapUsadoTotalBytes(heapUsedTotal);
		resumo.setHeapMaximoTotalBytes(heapMaxTotal);
		resumo.setHeapUsoMedioPercent(heapPctCount > 0 ? round2(heapPctSum / heapPctCount) : 0.0);
		resumo.setRamUsadaTotalBytes(ramUsedTotal);
		resumo.setRamTotalBytes(ramTotal);
		resumo.setRamUsoMedioPercent(ramPctCount > 0 ? round2(ramPctSum / ramPctCount) : 0.0);
		resumo.setThreadsAtivasTotal(threadsTotal);
		resumo.setDeadlocksTotal(deadlocksTotal);
		resumo.setRequisicoesTotalCluster(reqTotal);
		resumo.setRequisicoesPorSegundoTotal(reqRpsTotal);
		resumo.setRequisicoesUltimoMinutoTotal(reqMinTotal);
		resumo.setRequisicoesEmAndamentoTotal(reqInFlightTotal);
		resumo.setErrosHttpTotal(reqErrorsTotal);
		resumo.setTempoMedioRespostaClusterMs(
			reqLatencyCount > 0 ? round2(reqLatencySum / reqLatencyCount) : 0.0);

		cluster.setResumoCluster(resumo);
		return cluster;
	}

	private static NodeSnapshotDTO buildOfflineSnapshot(
		NodeEndpoint endpoint, long latencyMs, Throwable throwable) {

		NodeSnapshotDTO node = new NodeSnapshotDTO();
		node.setId(endpoint.getId());
		node.setNome(endpoint.getNome());
		node.setUrl(endpoint.getBaseUrl());
		node.setLocal(false);
		node.setOnline(false);
		node.setStatusGeral(ClusterMetricsDTO.STATUS_OFFLINE);
		node.setLatenciaMs(Math.max(1L, latencyMs));
		node.setErro(extractShortError(throwable));
		return node;
	}

	private static long readJsonLong(JSONObject json, String key) {
		long value = json.getLong(key, 0L);
		if (value > 0L) {
			return value;
		}
		double asDouble = json.getDouble(key, 0.0);
		if (Double.isFinite(asDouble) && asDouble > 0.0) {
			return Math.max(1L, Math.round(asDouble));
		}
		return 0L;
	}

	private static String extractShortError(Throwable exception) {
		Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
		String msg = cause.getMessage();
		if (msg == null || msg.trim().isEmpty()) {
			return cause.getClass().getSimpleName();
		}
		return msg.trim();
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private static ExecutorService createDaemonPool() {
		AtomicInteger counter = new AtomicInteger(1);
		ThreadFactory factory = runnable -> {
			Thread thread = new Thread(runnable, "monitoramento-fanout-" + counter.getAndIncrement());
			thread.setDaemon(true);
			return thread;
		};
		return Executors.newFixedThreadPool(MAX_FANOUT_THREADS, factory);
	}

	public static final class HttpResponseResult {

		public final int statusCode;
		public final String body;

		public HttpResponseResult(int statusCode, String body) {
			this.statusCode = statusCode;
			this.body = body != null ? body : "";
		}

	}

	public static final class GcExecutionResult {

		private final boolean success;
		private final String nodeId;
		private final String nodeNome;
		private final String message;
		private final long heapAntesBytes;
		private final long heapDepoisBytes;
		private final long memoriaLiberadaBytes;
		private final JSONObject metricasJson;

		private GcExecutionResult(
			boolean success,
			String nodeId,
			String nodeNome,
			String message,
			long heapAntesBytes,
			long heapDepoisBytes,
			long memoriaLiberadaBytes,
			JSONObject metricasJson) {

			this.success = success;
			this.nodeId = nodeId;
			this.nodeNome = nodeNome;
			this.message = message;
			this.heapAntesBytes = heapAntesBytes;
			this.heapDepoisBytes = heapDepoisBytes;
			this.memoriaLiberadaBytes = memoriaLiberadaBytes;
			this.metricasJson = metricasJson;
		}

		public static GcExecutionResult success(
			String nodeId,
			String nodeNome,
			String message,
			long heapAntesBytes,
			long heapDepoisBytes,
			long memoriaLiberadaBytes,
			JSONObject metricasJson) {

			return new GcExecutionResult(
				true, nodeId, nodeNome, message, heapAntesBytes, heapDepoisBytes,
				memoriaLiberadaBytes, metricasJson);
		}

		public static GcExecutionResult error(String message) {
			return new GcExecutionResult(false, "", "", message, 0L, 0L, 0L, null);
		}

		public boolean isSuccess() {
			return success;
		}

		public String getNodeId() {
			return nodeId;
		}

		public String getNodeNome() {
			return nodeNome;
		}

		public String getMessage() {
			return message;
		}

		public long getHeapAntesBytes() {
			return heapAntesBytes;
		}

		public long getHeapDepoisBytes() {
			return heapDepoisBytes;
		}

		public long getMemoriaLiberadaBytes() {
			return memoriaLiberadaBytes;
		}

		public JSONObject getMetricasJson() {
			return metricasJson;
		}

	}

}
