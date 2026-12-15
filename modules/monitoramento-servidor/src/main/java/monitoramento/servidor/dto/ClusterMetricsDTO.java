package monitoramento.servidor.dto;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Snapshot consolidado de monitoramento multi-nó (cluster) retornado pelo
 * fan-out HTTP paralelo entre os servidores Liferay.
 */
public class ClusterMetricsDTO {

	public static final String STATUS_OFFLINE = "OFFLINE";

	private boolean modoCluster;
	private String statusGeral = ServerMetricsDTO.STATUS_SAUDAVEL;
	private String coletadoEm = "";
	private long coletadoEmEpochMs;
	private int totalNos;
	private int nosOnline;
	private int nosOffline;
	private int nosSaudaveis;
	private int nosAtencao;
	private int nosCriticos;
	private ResumoClusterDTO resumoCluster = new ResumoClusterDTO();
	private List<NodeSnapshotDTO> nos = new ArrayList<>();

	public boolean isModoCluster() {
		return modoCluster;
	}

	public void setModoCluster(boolean modoCluster) {
		this.modoCluster = modoCluster;
	}

	public String getStatusGeral() {
		return statusGeral;
	}

	public void setStatusGeral(String statusGeral) {
		this.statusGeral = statusGeral != null ? statusGeral : ServerMetricsDTO.STATUS_SAUDAVEL;
	}

	public String getColetadoEm() {
		return coletadoEm;
	}

	public void setColetadoEm(String coletadoEm) {
		this.coletadoEm = coletadoEm != null ? coletadoEm : "";
	}

	public long getColetadoEmEpochMs() {
		return coletadoEmEpochMs;
	}

	public void setColetadoEmEpochMs(long coletadoEmEpochMs) {
		this.coletadoEmEpochMs = coletadoEmEpochMs;
	}

	public int getTotalNos() {
		return totalNos;
	}

	public void setTotalNos(int totalNos) {
		this.totalNos = totalNos;
	}

	public int getNosOnline() {
		return nosOnline;
	}

	public void setNosOnline(int nosOnline) {
		this.nosOnline = nosOnline;
	}

	public int getNosOffline() {
		return nosOffline;
	}

	public void setNosOffline(int nosOffline) {
		this.nosOffline = nosOffline;
	}

	public int getNosSaudaveis() {
		return nosSaudaveis;
	}

	public void setNosSaudaveis(int nosSaudaveis) {
		this.nosSaudaveis = nosSaudaveis;
	}

	public int getNosAtencao() {
		return nosAtencao;
	}

	public void setNosAtencao(int nosAtencao) {
		this.nosAtencao = nosAtencao;
	}

	public int getNosCriticos() {
		return nosCriticos;
	}

	public void setNosCriticos(int nosCriticos) {
		this.nosCriticos = nosCriticos;
	}

	public ResumoClusterDTO getResumoCluster() {
		return resumoCluster;
	}

	public void setResumoCluster(ResumoClusterDTO resumoCluster) {
		this.resumoCluster = resumoCluster != null ? resumoCluster : new ResumoClusterDTO();
	}

	public List<NodeSnapshotDTO> getNos() {
		return Collections.unmodifiableList(nos);
	}

	public void setNos(List<NodeSnapshotDTO> nos) {
		this.nos = nos != null ? new ArrayList<>(nos) : new ArrayList<>();
	}

	public JSONObject toJSONObject() {
		JSONObject json = JSONFactoryUtil.createJSONObject();
		json.put("modoCluster", modoCluster);
		json.put("statusGeral", statusGeral);
		json.put("coletadoEm", coletadoEm);
		json.put("coletadoEmEpochMs", coletadoEmEpochMs);
		json.put("totalNos", totalNos);
		json.put("nosOnline", nosOnline);
		json.put("nosOffline", nosOffline);
		json.put("nosSaudaveis", nosSaudaveis);
		json.put("nosAtencao", nosAtencao);
		json.put("nosCriticos", nosCriticos);
		json.put("resumoCluster", resumoCluster.toJSONObject());

		JSONArray nosArray = JSONFactoryUtil.createJSONArray();
		for (NodeSnapshotDTO node : nos) {
			nosArray.put(node.toJSONObject());
		}
		json.put("nos", nosArray);

		return json;
	}

	public static class ResumoClusterDTO {

		private double cpuMediaSistemaPercent = -1.0;
		private double cpuMediaJvmPercent = -1.0;
		private long heapUsadoTotalBytes;
		private long heapMaximoTotalBytes;
		private double heapUsoMedioPercent;
		private long ramUsadaTotalBytes;
		private long ramTotalBytes;
		private double ramUsoMedioPercent;
		private int threadsAtivasTotal;
		private int deadlocksTotal;
		private long requisicoesTotalCluster;
		private long requisicoesPorSegundoTotal;
		private long requisicoesUltimoMinutoTotal;
		private int requisicoesEmAndamentoTotal;
		private long errosHttpTotal;
		private double tempoMedioRespostaClusterMs;

		public double getCpuMediaSistemaPercent() {
			return cpuMediaSistemaPercent;
		}

		public void setCpuMediaSistemaPercent(double cpuMediaSistemaPercent) {
			this.cpuMediaSistemaPercent = cpuMediaSistemaPercent;
		}

		public double getCpuMediaJvmPercent() {
			return cpuMediaJvmPercent;
		}

		public void setCpuMediaJvmPercent(double cpuMediaJvmPercent) {
			this.cpuMediaJvmPercent = cpuMediaJvmPercent;
		}

		public long getHeapUsadoTotalBytes() {
			return heapUsadoTotalBytes;
		}

		public void setHeapUsadoTotalBytes(long heapUsadoTotalBytes) {
			this.heapUsadoTotalBytes = heapUsadoTotalBytes;
		}

		public long getHeapMaximoTotalBytes() {
			return heapMaximoTotalBytes;
		}

		public void setHeapMaximoTotalBytes(long heapMaximoTotalBytes) {
			this.heapMaximoTotalBytes = heapMaximoTotalBytes;
		}

		public double getHeapUsoMedioPercent() {
			return heapUsoMedioPercent;
		}

		public void setHeapUsoMedioPercent(double heapUsoMedioPercent) {
			this.heapUsoMedioPercent = heapUsoMedioPercent;
		}

		public long getRamUsadaTotalBytes() {
			return ramUsadaTotalBytes;
		}

		public void setRamUsadaTotalBytes(long ramUsadaTotalBytes) {
			this.ramUsadaTotalBytes = ramUsadaTotalBytes;
		}

		public long getRamTotalBytes() {
			return ramTotalBytes;
		}

		public void setRamTotalBytes(long ramTotalBytes) {
			this.ramTotalBytes = ramTotalBytes;
		}

		public double getRamUsoMedioPercent() {
			return ramUsoMedioPercent;
		}

		public void setRamUsoMedioPercent(double ramUsoMedioPercent) {
			this.ramUsoMedioPercent = ramUsoMedioPercent;
		}

		public int getThreadsAtivasTotal() {
			return threadsAtivasTotal;
		}

		public void setThreadsAtivasTotal(int threadsAtivasTotal) {
			this.threadsAtivasTotal = threadsAtivasTotal;
		}

		public int getDeadlocksTotal() {
			return deadlocksTotal;
		}

		public void setDeadlocksTotal(int deadlocksTotal) {
			this.deadlocksTotal = deadlocksTotal;
		}

		public long getRequisicoesTotalCluster() {
			return requisicoesTotalCluster;
		}

		public void setRequisicoesTotalCluster(long requisicoesTotalCluster) {
			this.requisicoesTotalCluster = requisicoesTotalCluster;
		}

		public long getRequisicoesPorSegundoTotal() {
			return requisicoesPorSegundoTotal;
		}

		public void setRequisicoesPorSegundoTotal(long requisicoesPorSegundoTotal) {
			this.requisicoesPorSegundoTotal = Math.max(0L, requisicoesPorSegundoTotal);
		}

		public long getRequisicoesUltimoMinutoTotal() {
			return requisicoesUltimoMinutoTotal;
		}

		public void setRequisicoesUltimoMinutoTotal(long requisicoesUltimoMinutoTotal) {
			this.requisicoesUltimoMinutoTotal = requisicoesUltimoMinutoTotal;
		}

		public int getRequisicoesEmAndamentoTotal() {
			return requisicoesEmAndamentoTotal;
		}

		public void setRequisicoesEmAndamentoTotal(int requisicoesEmAndamentoTotal) {
			this.requisicoesEmAndamentoTotal = requisicoesEmAndamentoTotal;
		}

		public long getErrosHttpTotal() {
			return errosHttpTotal;
		}

		public void setErrosHttpTotal(long errosHttpTotal) {
			this.errosHttpTotal = errosHttpTotal;
		}

		public double getTempoMedioRespostaClusterMs() {
			return tempoMedioRespostaClusterMs;
		}

		public void setTempoMedioRespostaClusterMs(double tempoMedioRespostaClusterMs) {
			this.tempoMedioRespostaClusterMs = tempoMedioRespostaClusterMs;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("cpuMediaSistemaPercent", cpuMediaSistemaPercent);
			json.put("cpuMediaJvmPercent", cpuMediaJvmPercent);
			json.put("heapUsadoTotalBytes", heapUsadoTotalBytes);
			json.put("heapMaximoTotalBytes", heapMaximoTotalBytes);
			json.put("heapUsoMedioPercent", heapUsoMedioPercent);
			json.put("ramUsadaTotalBytes", ramUsadaTotalBytes);
			json.put("ramTotalBytes", ramTotalBytes);
			json.put("ramUsoMedioPercent", ramUsoMedioPercent);
			json.put("threadsAtivasTotal", threadsAtivasTotal);
			json.put("deadlocksTotal", deadlocksTotal);
			json.put("requisicoesTotalCluster", requisicoesTotalCluster);
			json.put("requisicoesPorSegundoTotal", requisicoesPorSegundoTotal);
			json.put("requisicoesUltimoMinutoTotal", requisicoesUltimoMinutoTotal);
			json.put("requisicoesEmAndamentoTotal", requisicoesEmAndamentoTotal);
			json.put("errosHttpTotal", errosHttpTotal);
			json.put("tempoMedioRespostaClusterMs", tempoMedioRespostaClusterMs);
			return json;
		}

	}

	public static class NodeSnapshotDTO {

		private String id = "";
		private String nome = "";
		private String url = "";
		private boolean local;
		private boolean online;
		private String statusGeral = STATUS_OFFLINE;
		private long latenciaMs;
		private String erro = "";
		private JSONObject metricasJson;

		public String getId() {
			return id;
		}

		public void setId(String id) {
			this.id = id != null ? id : "";
		}

		public String getNome() {
			return nome;
		}

		public void setNome(String nome) {
			this.nome = nome != null ? nome : "";
		}

		public String getUrl() {
			return url;
		}

		public void setUrl(String url) {
			this.url = url != null ? url : "";
		}

		public boolean isLocal() {
			return local;
		}

		public void setLocal(boolean local) {
			this.local = local;
		}

		public boolean isOnline() {
			return online;
		}

		public void setOnline(boolean online) {
			this.online = online;
		}

		public String getStatusGeral() {
			return statusGeral;
		}

		public void setStatusGeral(String statusGeral) {
			this.statusGeral = statusGeral != null ? statusGeral : STATUS_OFFLINE;
		}

		public long getLatenciaMs() {
			return latenciaMs;
		}

		public void setLatenciaMs(long latenciaMs) {
			this.latenciaMs = Math.max(0L, latenciaMs);
		}

		public String getErro() {
			return erro;
		}

		public void setErro(String erro) {
			this.erro = erro != null ? erro : "";
		}

		public JSONObject getMetricasJson() {
			return metricasJson;
		}

		public void setMetricasJson(JSONObject metricasJson) {
			this.metricasJson = metricasJson;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("id", id);
			json.put("nome", nome);
			json.put("url", url);
			json.put("local", local);
			json.put("online", online);
			json.put("statusGeral", statusGeral);
			json.put("latenciaMs", latenciaMs);
			json.put("erro", erro);
			if (metricasJson != null) {
				json.put("metricas", metricasJson);
			}
			return json;
		}

	}

}
