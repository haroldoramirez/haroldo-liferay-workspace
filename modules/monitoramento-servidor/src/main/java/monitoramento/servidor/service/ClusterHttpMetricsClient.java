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
import java.util.concurrent.TimeUnit;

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
 * Cliente de fan-out HTTP paralelo para coletar métricas de todos os nós
 * Liferay configurados no System Settings.
 */
@Component(immediate = true, service = ClusterHttpMetricsClient.class)
public class ClusterHttpMetricsClient {

	private static final Log _log = LogFactoryUtil.getLog(ClusterHttpMetricsClient.class);

	@Reference
	private MonitoramentoServidorConfigurationProvider _configurationProvider;

	private final ServerMetricsCollector _localCollector;
	private volatile ExecutorService _executor;
	private volatile HttpClient _httpClient;

	public ClusterHttpMetricsClient() {
		this(new ServerMetricsCollector(), null);
	}

	protected ClusterHttpMetricsClient(
		ServerMetricsCollector localCollector,
		MonitoramentoServidorConfigurationProvider configurationProvider) {

		_localCollector = localCollector != null ? localCollector : new ServerMetricsCollector();
		_configurationProvider = configurationProvider;
	}

	@Deactivate
	protected void deactivate() {
		ExecutorService executor = _executor;
		_executor = null;
		if (executor != null) {
			executor.shutdownNow();
		}
		_httpClient = null;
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

		ExecutorService executor = getOrCreateExecutor();
		List<CompletableFuture<NodeSnapshotDTO>> futures = new ArrayList<>(endpoints.size());
		long futureGuardTimeoutMs = Math.max(timeoutMs + 1000L, 2000L);
		for (NodeEndpoint endpoint : endpoints) {
			futures.add(
				CompletableFuture.supplyAsync(
						() -> fetchNodeMetrics(endpoint, token, timeoutMs),
						executor)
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

		HttpResponse<String> response = getOrCreateHttpClient().send(
			builder.build(), HttpResponse.BodyHandlers.ofString());

		return new HttpResponseResult(response.statusCode(), response.body());
	}

	private ExecutorService getOrCreateExecutor() {
		ExecutorService current = _executor;
		if (current != null && !current.isShutdown()) {
			return current;
		}
		synchronized (this) {
			if (_executor == null || _executor.isShutdown()) {
				_executor = Executors.newVirtualThreadPerTaskExecutor();
			}
			return _executor;
		}
	}

	private HttpClient getOrCreateHttpClient() {
		HttpClient current = _httpClient;
		if (current != null) {
			return current;
		}
		synchronized (this) {
			if (_httpClient == null) {
				_httpClient = HttpClient.newBuilder()
					.executor(getOrCreateExecutor())
					.connectTimeout(Duration.ofMillis(MonitoramentoServidorConfigurationProvider.DEFAULT_TIMEOUT_MS))
					.build();
			}
			return _httpClient;
		}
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

	public static final class HttpResponseResult {

		public final int statusCode;
		public final String body;

		public HttpResponseResult(int statusCode, String body) {
			this.statusCode = statusCode;
			this.body = body != null ? body : "";
		}

	}

}
