package monitoramento.servidor.dto;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Snapshot consolidado das métricas de saúde e desempenho do servidor onde o
 * Liferay está em execução.
 */
public class ServerMetricsDTO {

	public static final String STATUS_SAUDAVEL = "SAUDAVEL";
	public static final String STATUS_ATENCAO = "ATENCAO";
	public static final String STATUS_CRITICO = "CRITICO";

	private String statusGeral = STATUS_SAUDAVEL;
	private String coletadoEm = "";
	private long coletadoEmEpochMs;
	private List<AlertaDTO> alertas = new ArrayList<>();
	private AmbienteDTO ambiente = new AmbienteDTO();
	private CpuDTO cpu = new CpuDTO();
	private MemoriaDTO memoria = new MemoriaDTO();
	private ThreadsDTO threads = new ThreadsDTO();
	private ClassesDTO classes = new ClassesDTO();
	private RequisicoesDTO requisicoes = new RequisicoesDTO();
	private List<GarbageCollectorDTO> garbageCollectors = new ArrayList<>();
	private List<DiscoDTO> discos = new ArrayList<>();

	public String getStatusGeral() {
		return statusGeral;
	}

	public void setStatusGeral(String statusGeral) {
		this.statusGeral = statusGeral != null ? statusGeral : STATUS_SAUDAVEL;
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

	public List<AlertaDTO> getAlertas() {
		return Collections.unmodifiableList(alertas);
	}

	public void setAlertas(List<AlertaDTO> alertas) {
		this.alertas = alertas != null ? new ArrayList<>(alertas) : new ArrayList<>();
	}

	public AmbienteDTO getAmbiente() {
		return ambiente;
	}

	public void setAmbiente(AmbienteDTO ambiente) {
		this.ambiente = ambiente != null ? ambiente : new AmbienteDTO();
	}

	public CpuDTO getCpu() {
		return cpu;
	}

	public void setCpu(CpuDTO cpu) {
		this.cpu = cpu != null ? cpu : new CpuDTO();
	}

	public MemoriaDTO getMemoria() {
		return memoria;
	}

	public void setMemoria(MemoriaDTO memoria) {
		this.memoria = memoria != null ? memoria : new MemoriaDTO();
	}

	public ThreadsDTO getThreads() {
		return threads;
	}

	public void setThreads(ThreadsDTO threads) {
		this.threads = threads != null ? threads : new ThreadsDTO();
	}

	public ClassesDTO getClasses() {
		return classes;
	}

	public void setClasses(ClassesDTO classes) {
		this.classes = classes != null ? classes : new ClassesDTO();
	}

	public RequisicoesDTO getRequisicoes() {
		return requisicoes;
	}

	public void setRequisicoes(RequisicoesDTO requisicoes) {
		this.requisicoes = requisicoes != null ? requisicoes : new RequisicoesDTO();
	}

	public List<GarbageCollectorDTO> getGarbageCollectors() {
		return Collections.unmodifiableList(garbageCollectors);
	}

	public void setGarbageCollectors(List<GarbageCollectorDTO> garbageCollectors) {
		this.garbageCollectors = garbageCollectors != null
			? new ArrayList<>(garbageCollectors)
			: new ArrayList<>();
	}

	public List<DiscoDTO> getDiscos() {
		return Collections.unmodifiableList(discos);
	}

	public void setDiscos(List<DiscoDTO> discos) {
		this.discos = discos != null ? new ArrayList<>(discos) : new ArrayList<>();
	}

	public JSONObject toJSONObject() {
		JSONObject json = JSONFactoryUtil.createJSONObject();

		json.put("statusGeral", statusGeral);
		json.put("coletadoEm", coletadoEm);
		json.put("coletadoEmEpochMs", coletadoEmEpochMs);

		JSONArray alertasArray = JSONFactoryUtil.createJSONArray();
		for (AlertaDTO alerta : alertas) {
			alertasArray.put(alerta.toJSONObject());
		}
		json.put("alertas", alertasArray);

		json.put("ambiente", ambiente.toJSONObject());
		json.put("cpu", cpu.toJSONObject());
		json.put("memoria", memoria.toJSONObject());
		json.put("threads", threads.toJSONObject());
		json.put("classes", classes.toJSONObject());
		json.put("requisicoes", requisicoes.toJSONObject());

		JSONArray gcArray = JSONFactoryUtil.createJSONArray();
		for (GarbageCollectorDTO gc : garbageCollectors) {
			gcArray.put(gc.toJSONObject());
		}
		json.put("garbageCollectors", gcArray);

		JSONArray discosArray = JSONFactoryUtil.createJSONArray();
		for (DiscoDTO disco : discos) {
			discosArray.put(disco.toJSONObject());
		}
		json.put("discos", discosArray);

		return json;
	}

	public static class AlertaDTO {

		private final String nivel;
		private final String categoria;
		private final String mensagem;

		public AlertaDTO(String nivel, String categoria, String mensagem) {
			this.nivel = nivel != null ? nivel : STATUS_ATENCAO;
			this.categoria = categoria != null ? categoria : "";
			this.mensagem = mensagem != null ? mensagem : "";
		}

		public String getNivel() {
			return nivel;
		}

		public String getCategoria() {
			return categoria;
		}

		public String getMensagem() {
			return mensagem;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("nivel", nivel);
			json.put("categoria", categoria);
			json.put("mensagem", mensagem);
			return json;
		}

	}

	public static class AmbienteDTO {

		private String hostname = "";
		private String sistemaOperacional = "";
		private String versaoSO = "";
		private String arquitetura = "";
		private String javaVersion = "";
		private String javaVendor = "";
		private String javaVmName = "";
		private String liferayVersion = "";
		private String liferayReleaseInfo = "";
		private int liferayBuildNumber;
		private String servidorAplicacao = "";
		private long uptimeMs;
		private String uptimeFormatado = "";
		private String iniciadoEm = "";

		public String getHostname() {
			return hostname;
		}

		public void setHostname(String hostname) {
			this.hostname = hostname != null ? hostname : "";
		}

		public String getSistemaOperacional() {
			return sistemaOperacional;
		}

		public void setSistemaOperacional(String sistemaOperacional) {
			this.sistemaOperacional = sistemaOperacional != null ? sistemaOperacional : "";
		}

		public String getVersaoSO() {
			return versaoSO;
		}

		public void setVersaoSO(String versaoSO) {
			this.versaoSO = versaoSO != null ? versaoSO : "";
		}

		public String getArquitetura() {
			return arquitetura;
		}

		public void setArquitetura(String arquitetura) {
			this.arquitetura = arquitetura != null ? arquitetura : "";
		}

		public String getJavaVersion() {
			return javaVersion;
		}

		public void setJavaVersion(String javaVersion) {
			this.javaVersion = javaVersion != null ? javaVersion : "";
		}

		public String getJavaVendor() {
			return javaVendor;
		}

		public void setJavaVendor(String javaVendor) {
			this.javaVendor = javaVendor != null ? javaVendor : "";
		}

		public String getJavaVmName() {
			return javaVmName;
		}

		public void setJavaVmName(String javaVmName) {
			this.javaVmName = javaVmName != null ? javaVmName : "";
		}

		public String getLiferayVersion() {
			return liferayVersion;
		}

		public void setLiferayVersion(String liferayVersion) {
			this.liferayVersion = liferayVersion != null ? liferayVersion : "";
		}

		public String getLiferayReleaseInfo() {
			return liferayReleaseInfo;
		}

		public void setLiferayReleaseInfo(String liferayReleaseInfo) {
			this.liferayReleaseInfo = liferayReleaseInfo != null ? liferayReleaseInfo : "";
		}

		public int getLiferayBuildNumber() {
			return liferayBuildNumber;
		}

		public void setLiferayBuildNumber(int liferayBuildNumber) {
			this.liferayBuildNumber = liferayBuildNumber;
		}

		public String getServidorAplicacao() {
			return servidorAplicacao;
		}

		public void setServidorAplicacao(String servidorAplicacao) {
			this.servidorAplicacao = servidorAplicacao != null ? servidorAplicacao : "";
		}

		public long getUptimeMs() {
			return uptimeMs;
		}

		public void setUptimeMs(long uptimeMs) {
			this.uptimeMs = Math.max(0L, uptimeMs);
		}

		public String getUptimeFormatado() {
			return uptimeFormatado;
		}

		public void setUptimeFormatado(String uptimeFormatado) {
			this.uptimeFormatado = uptimeFormatado != null ? uptimeFormatado : "";
		}

		public String getIniciadoEm() {
			return iniciadoEm;
		}

		public void setIniciadoEm(String iniciadoEm) {
			this.iniciadoEm = iniciadoEm != null ? iniciadoEm : "";
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("hostname", hostname);
			json.put("sistemaOperacional", sistemaOperacional);
			json.put("versaoSO", versaoSO);
			json.put("arquitetura", arquitetura);
			json.put("javaVersion", javaVersion);
			json.put("javaVendor", javaVendor);
			json.put("javaVmName", javaVmName);
			json.put("liferayVersion", liferayVersion);
			json.put("liferayReleaseInfo", liferayReleaseInfo);
			json.put("liferayBuildNumber", liferayBuildNumber);
			json.put("servidorAplicacao", servidorAplicacao);
			json.put("uptimeMs", uptimeMs);
			json.put("uptimeFormatado", uptimeFormatado);
			json.put("iniciadoEm", iniciadoEm);
			return json;
		}

	}

	public static class CpuDTO {

		private int processadoresDisponiveis;
		private double usoSistemaPercent = -1.0;
		private double usoJvmPercent = -1.0;
		private double loadAverage = -1.0;

		public int getProcessadoresDisponiveis() {
			return processadoresDisponiveis;
		}

		public void setProcessadoresDisponiveis(int processadoresDisponiveis) {
			this.processadoresDisponiveis = processadoresDisponiveis;
		}

		public double getUsoSistemaPercent() {
			return usoSistemaPercent;
		}

		public void setUsoSistemaPercent(double usoSistemaPercent) {
			this.usoSistemaPercent = usoSistemaPercent;
		}

		public double getUsoJvmPercent() {
			return usoJvmPercent;
		}

		public void setUsoJvmPercent(double usoJvmPercent) {
			this.usoJvmPercent = usoJvmPercent;
		}

		public double getLoadAverage() {
			return loadAverage;
		}

		public void setLoadAverage(double loadAverage) {
			this.loadAverage = loadAverage;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("processadoresDisponiveis", processadoresDisponiveis);
			json.put("usoSistemaPercent", usoSistemaPercent);
			json.put("usoJvmPercent", usoJvmPercent);
			json.put("loadAverage", loadAverage);
			return json;
		}

	}

	public static class MemoriaBlocoDTO {

		private long inicialBytes;
		private long usadoBytes;
		private long comprometidoBytes;
		private long maximoBytes;
		private double usoPercent;

		public long getInicialBytes() {
			return inicialBytes;
		}

		public void setInicialBytes(long inicialBytes) {
			this.inicialBytes = inicialBytes;
		}

		public long getUsadoBytes() {
			return usadoBytes;
		}

		public void setUsadoBytes(long usadoBytes) {
			this.usadoBytes = usadoBytes;
		}

		public long getComprometidoBytes() {
			return comprometidoBytes;
		}

		public void setComprometidoBytes(long comprometidoBytes) {
			this.comprometidoBytes = comprometidoBytes;
		}

		public long getMaximoBytes() {
			return maximoBytes;
		}

		public void setMaximoBytes(long maximoBytes) {
			this.maximoBytes = maximoBytes;
		}

		public double getUsoPercent() {
			return usoPercent;
		}

		public void setUsoPercent(double usoPercent) {
			this.usoPercent = usoPercent;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("inicialBytes", inicialBytes);
			json.put("usadoBytes", usadoBytes);
			json.put("comprometidoBytes", comprometidoBytes);
			json.put("maximoBytes", maximoBytes);
			json.put("usoPercent", usoPercent);
			return json;
		}

	}

	public static class MemoriaSistemaDTO {

		private boolean disponivel;
		private long totalBytes;
		private long usadoBytes;
		private long livreBytes;
		private double usoPercent;

		public boolean isDisponivel() {
			return disponivel;
		}

		public void setDisponivel(boolean disponivel) {
			this.disponivel = disponivel;
		}

		public long getTotalBytes() {
			return totalBytes;
		}

		public void setTotalBytes(long totalBytes) {
			this.totalBytes = totalBytes;
		}

		public long getUsadoBytes() {
			return usadoBytes;
		}

		public void setUsadoBytes(long usadoBytes) {
			this.usadoBytes = usadoBytes;
		}

		public long getLivreBytes() {
			return livreBytes;
		}

		public void setLivreBytes(long livreBytes) {
			this.livreBytes = livreBytes;
		}

		public double getUsoPercent() {
			return usoPercent;
		}

		public void setUsoPercent(double usoPercent) {
			this.usoPercent = usoPercent;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("disponivel", disponivel);
			json.put("totalBytes", totalBytes);
			json.put("usadoBytes", usadoBytes);
			json.put("livreBytes", livreBytes);
			json.put("usoPercent", usoPercent);
			return json;
		}

	}

	public static class MemoriaPoolDTO {

		private String nome = "";
		private String tipo = "";
		private long usadoBytes;
		private long comprometidoBytes;
		private long maximoBytes;
		private double usoPercent;

		public String getNome() {
			return nome;
		}

		public void setNome(String nome) {
			this.nome = nome != null ? nome : "";
		}

		public String getTipo() {
			return tipo;
		}

		public void setTipo(String tipo) {
			this.tipo = tipo != null ? tipo : "";
		}

		public long getUsadoBytes() {
			return usadoBytes;
		}

		public void setUsadoBytes(long usadoBytes) {
			this.usadoBytes = usadoBytes;
		}

		public long getComprometidoBytes() {
			return comprometidoBytes;
		}

		public void setComprometidoBytes(long comprometidoBytes) {
			this.comprometidoBytes = comprometidoBytes;
		}

		public long getMaximoBytes() {
			return maximoBytes;
		}

		public void setMaximoBytes(long maximoBytes) {
			this.maximoBytes = maximoBytes;
		}

		public double getUsoPercent() {
			return usoPercent;
		}

		public void setUsoPercent(double usoPercent) {
			this.usoPercent = usoPercent;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("nome", nome);
			json.put("tipo", tipo);
			json.put("usadoBytes", usadoBytes);
			json.put("comprometidoBytes", comprometidoBytes);
			json.put("maximoBytes", maximoBytes);
			json.put("usoPercent", usoPercent);
			return json;
		}

	}

	public static class MemoriaDTO {

		private MemoriaBlocoDTO heap = new MemoriaBlocoDTO();
		private MemoriaBlocoDTO nonHeap = new MemoriaBlocoDTO();
		private MemoriaSistemaDTO fisica = new MemoriaSistemaDTO();
		private MemoriaSistemaDTO swap = new MemoriaSistemaDTO();
		private List<MemoriaPoolDTO> pools = new ArrayList<>();

		public MemoriaBlocoDTO getHeap() {
			return heap;
		}

		public void setHeap(MemoriaBlocoDTO heap) {
			this.heap = heap != null ? heap : new MemoriaBlocoDTO();
		}

		public MemoriaBlocoDTO getNonHeap() {
			return nonHeap;
		}

		public void setNonHeap(MemoriaBlocoDTO nonHeap) {
			this.nonHeap = nonHeap != null ? nonHeap : new MemoriaBlocoDTO();
		}

		public MemoriaSistemaDTO getFisica() {
			return fisica;
		}

		public void setFisica(MemoriaSistemaDTO fisica) {
			this.fisica = fisica != null ? fisica : new MemoriaSistemaDTO();
		}

		public MemoriaSistemaDTO getSwap() {
			return swap;
		}

		public void setSwap(MemoriaSistemaDTO swap) {
			this.swap = swap != null ? swap : new MemoriaSistemaDTO();
		}

		public List<MemoriaPoolDTO> getPools() {
			return Collections.unmodifiableList(pools);
		}

		public void setPools(List<MemoriaPoolDTO> pools) {
			this.pools = pools != null ? new ArrayList<>(pools) : new ArrayList<>();
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("heap", heap.toJSONObject());
			json.put("nonHeap", nonHeap.toJSONObject());
			json.put("fisica", fisica.toJSONObject());
			json.put("swap", swap.toJSONObject());

			JSONArray poolsArray = JSONFactoryUtil.createJSONArray();
			for (MemoriaPoolDTO pool : pools) {
				poolsArray.put(pool.toJSONObject());
			}
			json.put("pools", poolsArray);
			return json;
		}

	}

	public static class ThreadsDTO {

		private int ativas;
		private int pico;
		private int daemon;
		private long totalIniciadas;
		private int deadlocks;
		private Map<String, Integer> porEstado = new LinkedHashMap<>();

		public int getAtivas() {
			return ativas;
		}

		public void setAtivas(int ativas) {
			this.ativas = ativas;
		}

		public int getPico() {
			return pico;
		}

		public void setPico(int pico) {
			this.pico = pico;
		}

		public int getDaemon() {
			return daemon;
		}

		public void setDaemon(int daemon) {
			this.daemon = daemon;
		}

		public long getTotalIniciadas() {
			return totalIniciadas;
		}

		public void setTotalIniciadas(long totalIniciadas) {
			this.totalIniciadas = totalIniciadas;
		}

		public int getDeadlocks() {
			return deadlocks;
		}

		public void setDeadlocks(int deadlocks) {
			this.deadlocks = deadlocks;
		}

		public Map<String, Integer> getPorEstado() {
			return Collections.unmodifiableMap(porEstado);
		}

		public void setPorEstado(Map<String, Integer> porEstado) {
			this.porEstado = porEstado != null
				? new LinkedHashMap<>(porEstado)
				: new LinkedHashMap<>();
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("ativas", ativas);
			json.put("pico", pico);
			json.put("daemon", daemon);
			json.put("totalIniciadas", totalIniciadas);
			json.put("deadlocks", deadlocks);

			JSONObject estadosJson = JSONFactoryUtil.createJSONObject();
			for (Map.Entry<String, Integer> entry : porEstado.entrySet()) {
				estadosJson.put(entry.getKey(), entry.getValue());
			}
			json.put("porEstado", estadosJson);
			return json;
		}

	}

	public static class ClassesDTO {

		private int carregadas;
		private long totalCarregadas;
		private long descarregadas;

		public int getCarregadas() {
			return carregadas;
		}

		public void setCarregadas(int carregadas) {
			this.carregadas = carregadas;
		}

		public long getTotalCarregadas() {
			return totalCarregadas;
		}

		public void setTotalCarregadas(long totalCarregadas) {
			this.totalCarregadas = totalCarregadas;
		}

		public long getDescarregadas() {
			return descarregadas;
		}

		public void setDescarregadas(long descarregadas) {
			this.descarregadas = descarregadas;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("carregadas", carregadas);
			json.put("totalCarregadas", totalCarregadas);
			json.put("descarregadas", descarregadas);
			return json;
		}

	}

	public static class GarbageCollectorDTO {

		private String nome = "";
		private long execucoes;
		private long tempoTotalMs;
		private double tempoMedioMs;

		public String getNome() {
			return nome;
		}

		public void setNome(String nome) {
			this.nome = nome != null ? nome : "";
		}

		public long getExecucoes() {
			return execucoes;
		}

		public void setExecucoes(long execucoes) {
			this.execucoes = execucoes;
		}

		public long getTempoTotalMs() {
			return tempoTotalMs;
		}

		public void setTempoTotalMs(long tempoTotalMs) {
			this.tempoTotalMs = tempoTotalMs;
		}

		public double getTempoMedioMs() {
			return tempoMedioMs;
		}

		public void setTempoMedioMs(double tempoMedioMs) {
			this.tempoMedioMs = tempoMedioMs;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("nome", nome);
			json.put("execucoes", execucoes);
			json.put("tempoTotalMs", tempoTotalMs);
			json.put("tempoMedioMs", tempoMedioMs);
			return json;
		}

	}

	public static class DiscoDTO {

		private String caminho = "";
		private long totalBytes;
		private long usadoBytes;
		private long livreBytes;
		private long disponivelBytes;
		private double usoPercent;

		public String getCaminho() {
			return caminho;
		}

		public void setCaminho(String caminho) {
			this.caminho = caminho != null ? caminho : "";
		}

		public long getTotalBytes() {
			return totalBytes;
		}

		public void setTotalBytes(long totalBytes) {
			this.totalBytes = totalBytes;
		}

		public long getUsadoBytes() {
			return usadoBytes;
		}

		public void setUsadoBytes(long usadoBytes) {
			this.usadoBytes = usadoBytes;
		}

		public long getLivreBytes() {
			return livreBytes;
		}

		public void setLivreBytes(long livreBytes) {
			this.livreBytes = livreBytes;
		}

		public long getDisponivelBytes() {
			return disponivelBytes;
		}

		public void setDisponivelBytes(long disponivelBytes) {
			this.disponivelBytes = disponivelBytes;
		}

		public double getUsoPercent() {
			return usoPercent;
		}

		public void setUsoPercent(double usoPercent) {
			this.usoPercent = usoPercent;
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("caminho", caminho);
			json.put("totalBytes", totalBytes);
			json.put("usadoBytes", usadoBytes);
			json.put("livreBytes", livreBytes);
			json.put("disponivelBytes", disponivelBytes);
			json.put("usoPercent", usoPercent);
			return json;
		}

	}

	public static class ErroHttpDTO {

		private String ocorridoEm = "";
		private long ocorridoEmEpochMs;
		private int status;
		private String metodo = "HTTP";
		private String uri = "/";
		private long duracaoMs;
		private String mensagem = "";

		public ErroHttpDTO() {
		}

		public ErroHttpDTO(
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

		public void setOcorridoEm(String ocorridoEm) {
			this.ocorridoEm = ocorridoEm != null ? ocorridoEm : "";
		}

		public long getOcorridoEmEpochMs() {
			return ocorridoEmEpochMs;
		}

		public void setOcorridoEmEpochMs(long ocorridoEmEpochMs) {
			this.ocorridoEmEpochMs = ocorridoEmEpochMs;
		}

		public int getStatus() {
			return status;
		}

		public void setStatus(int status) {
			this.status = status;
		}

		public String getMetodo() {
			return metodo;
		}

		public void setMetodo(String metodo) {
			this.metodo = metodo != null ? metodo : "HTTP";
		}

		public String getUri() {
			return uri;
		}

		public void setUri(String uri) {
			this.uri = uri != null ? uri : "/";
		}

		public long getDuracaoMs() {
			return duracaoMs;
		}

		public void setDuracaoMs(long duracaoMs) {
			this.duracaoMs = Math.max(0L, duracaoMs);
		}

		public String getMensagem() {
			return mensagem;
		}

		public void setMensagem(String mensagem) {
			this.mensagem = mensagem != null ? mensagem : "";
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("ocorridoEm", ocorridoEm);
			json.put("ocorridoEmEpochMs", ocorridoEmEpochMs);
			json.put("status", status);
			json.put("metodo", metodo);
			json.put("uri", uri);
			json.put("duracaoMs", duracaoMs);
			json.put("mensagem", mensagem);
			return json;
		}

	}

	public static class RequisicoesDTO {

		private long totalRequisicoes;
		private long requisicoesPorSegundo;
		private long requisicoesUltimoMinuto;
		private int emAndamento;
		private long picoRequisicoesPorSegundo;
		private long totalErros;
		private long totalErros4xx;
		private long totalErros5xx;
		private double tempoMedioRespostaMs;
		private long bytesEnviados;
		private long bytesRecebidos;
		private String fonte = "";
		private List<ErroHttpDTO> ultimosErros = new ArrayList<>();

		public long getTotalRequisicoes() {
			return totalRequisicoes;
		}

		public void setTotalRequisicoes(long totalRequisicoes) {
			this.totalRequisicoes = Math.max(0L, totalRequisicoes);
		}

		public long getRequisicoesPorSegundo() {
			return requisicoesPorSegundo;
		}

		public void setRequisicoesPorSegundo(long requisicoesPorSegundo) {
			this.requisicoesPorSegundo = Math.max(0L, requisicoesPorSegundo);
		}

		public long getRequisicoesUltimoMinuto() {
			return requisicoesUltimoMinuto;
		}

		public void setRequisicoesUltimoMinuto(long requisicoesUltimoMinuto) {
			this.requisicoesUltimoMinuto = Math.max(0L, requisicoesUltimoMinuto);
		}

		public int getEmAndamento() {
			return emAndamento;
		}

		public void setEmAndamento(int emAndamento) {
			this.emAndamento = Math.max(0, emAndamento);
		}

		public long getPicoRequisicoesPorSegundo() {
			return picoRequisicoesPorSegundo;
		}

		public void setPicoRequisicoesPorSegundo(long picoRequisicoesPorSegundo) {
			this.picoRequisicoesPorSegundo = Math.max(0L, picoRequisicoesPorSegundo);
		}

		public long getTotalErros() {
			return totalErros;
		}

		public void setTotalErros(long totalErros) {
			this.totalErros = Math.max(0L, totalErros);
		}

		public long getTotalErros4xx() {
			return totalErros4xx;
		}

		public void setTotalErros4xx(long totalErros4xx) {
			this.totalErros4xx = Math.max(0L, totalErros4xx);
		}

		public long getTotalErros5xx() {
			return totalErros5xx;
		}

		public void setTotalErros5xx(long totalErros5xx) {
			this.totalErros5xx = Math.max(0L, totalErros5xx);
		}

		public double getTempoMedioRespostaMs() {
			return tempoMedioRespostaMs;
		}

		public void setTempoMedioRespostaMs(double tempoMedioRespostaMs) {
			this.tempoMedioRespostaMs = Math.max(0.0, tempoMedioRespostaMs);
		}

		public long getBytesEnviados() {
			return bytesEnviados;
		}

		public void setBytesEnviados(long bytesEnviados) {
			this.bytesEnviados = Math.max(0L, bytesEnviados);
		}

		public long getBytesRecebidos() {
			return bytesRecebidos;
		}

		public void setBytesRecebidos(long bytesRecebidos) {
			this.bytesRecebidos = Math.max(0L, bytesRecebidos);
		}

		public String getFonte() {
			return fonte;
		}

		public void setFonte(String fonte) {
			this.fonte = fonte != null ? fonte : "";
		}

		public List<ErroHttpDTO> getUltimosErros() {
			return Collections.unmodifiableList(ultimosErros);
		}

		public void setUltimosErros(List<ErroHttpDTO> ultimosErros) {
			this.ultimosErros = ultimosErros != null
				? new ArrayList<>(ultimosErros)
				: new ArrayList<>();
		}

		public JSONObject toJSONObject() {
			JSONObject json = JSONFactoryUtil.createJSONObject();
			json.put("totalRequisicoes", totalRequisicoes);
			json.put("requisicoesPorSegundo", requisicoesPorSegundo);
			json.put("requisicoesUltimoMinuto", requisicoesUltimoMinuto);
			json.put("emAndamento", emAndamento);
			json.put("picoRequisicoesPorSegundo", picoRequisicoesPorSegundo);
			json.put("totalErros", totalErros);
			json.put("totalErros4xx", totalErros4xx);
			json.put("totalErros5xx", totalErros5xx);
			json.put("tempoMedioRespostaMs", tempoMedioRespostaMs);
			json.put("bytesEnviados", bytesEnviados);
			json.put("bytesRecebidos", bytesRecebidos);
			json.put("fonte", fonte);

			JSONArray errosArray = JSONFactoryUtil.createJSONArray();
			for (ErroHttpDTO erro : ultimosErros) {
				errosArray.put(erro.toJSONObject());
			}
			json.put("ultimosErros", errosArray);
			return json;
		}

	}

}
