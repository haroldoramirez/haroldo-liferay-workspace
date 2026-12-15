package monitoramento.servidor.service;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ReleaseInfo;

import java.io.File;
import java.lang.management.ClassLoadingMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.RuntimeMXBean;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.net.InetAddress;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.management.MBeanServer;
import javax.management.MBeanServerFactory;
import javax.management.ObjectName;

import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.AlertaDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.AmbienteDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.ClassesDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.CpuDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.DiscoDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.ErroHttpDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.GarbageCollectorDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.MemoriaBlocoDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.MemoriaDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.MemoriaPoolDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.MemoriaSistemaDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.RequisicoesDTO;
import monitoramento.servidor.dto.ServerMetricsDTO.ThreadsDTO;

/**
 * Coletor de métricas em tempo real da JVM, do sistema operacional e da
 * instância Liferay usando apenas APIs padrão do Java SE (JMX/ManagementFactory)
 * e utilitários do Liferay Portal Kernel.
 */
public class ServerMetricsCollector {

	public static final double HEAP_WARN_THRESHOLD = 75.0;
	public static final double HEAP_CRIT_THRESHOLD = 90.0;
	public static final double CPU_WARN_THRESHOLD = 75.0;
	public static final double CPU_CRIT_THRESHOLD = 90.0;
	public static final double RAM_WARN_THRESHOLD = 85.0;
	public static final double RAM_CRIT_THRESHOLD = 95.0;
	public static final double DISK_WARN_THRESHOLD = 85.0;
	public static final double DISK_CRIT_THRESHOLD = 95.0;

	private static final Log _log = LogFactoryUtil.getLog(ServerMetricsCollector.class);
	private static final String _OS_OBJECT_NAME = "java.lang:type=OperatingSystem";
	private static final String _TOMCAT_GRP_QUERY = "*:type=GlobalRequestProcessor,*";
	private static final String _TOMCAT_THREAD_POOL_QUERY = "*:type=ThreadPool,*";

	private static volatile boolean _jmxWarningLogged;

	private static volatile String _cachedHostname;

	private final RequestMetricsTracker _requestTracker;
	private final TomcatRequestRateTracker _tomcatRateTracker;

	public ServerMetricsCollector() {
		this(RequestMetricsTracker.getInstance(), TomcatRequestRateTracker.getInstance());
	}

	protected ServerMetricsCollector(RequestMetricsTracker requestTracker) {
		this(requestTracker, TomcatRequestRateTracker.getInstance());
	}

	protected ServerMetricsCollector(
		RequestMetricsTracker requestTracker,
		TomcatRequestRateTracker tomcatRateTracker) {

		_requestTracker = requestTracker != null ? requestTracker : RequestMetricsTracker.getInstance();
		_tomcatRateTracker = tomcatRateTracker != null ? tomcatRateTracker : TomcatRequestRateTracker.getInstance();
	}

	public ServerMetricsDTO collect(String servletServerInfo) {
		ServerMetricsDTO dto = new ServerMetricsDTO();

		Instant now = Instant.now();
		dto.setColetadoEm(now.toString());
		dto.setColetadoEmEpochMs(now.toEpochMilli());

		dto.setAmbiente(collectAmbiente(servletServerInfo));
		dto.setCpu(collectCpu());
		dto.setMemoria(collectMemoria());
		dto.setThreads(collectThreads());
		dto.setClasses(collectClasses());
		dto.setRequisicoes(collectRequisicoes());
		dto.setGarbageCollectors(collectGarbageCollectors());
		dto.setDiscos(collectDiscos());

		evaluateHealth(dto);

		return dto;
	}

	public long getCurrentHeapUsedBytes() {
		MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
		return heap != null ? Math.max(0L, heap.getUsed()) : 0L;
	}

	public void evaluateHealth(ServerMetricsDTO dto) {
		List<AlertaDTO> alertas = new ArrayList<>();
		boolean hasCritical = false;
		boolean hasWarning = false;

		double heapPercent = dto.getMemoria().getHeap().getUsoPercent();
		if (heapPercent >= HEAP_CRIT_THRESHOLD) {
			hasCritical = true;
			alertas.add(new AlertaDTO(
				ServerMetricsDTO.STATUS_CRITICO,
				"Memória Heap",
				String.format(Locale.ROOT, "Uso de memória Heap crítico (%.1f%%).", heapPercent)));
		}
		else if (heapPercent >= HEAP_WARN_THRESHOLD) {
			hasWarning = true;
			alertas.add(new AlertaDTO(
				ServerMetricsDTO.STATUS_ATENCAO,
				"Memória Heap",
				String.format(Locale.ROOT, "Uso de memória Heap elevado (%.1f%%).", heapPercent)));
		}

		MemoriaSistemaDTO ram = dto.getMemoria().getFisica();
		if (ram.isDisponivel()) {
			if (ram.getUsoPercent() >= RAM_CRIT_THRESHOLD) {
				hasCritical = true;
				alertas.add(new AlertaDTO(
					ServerMetricsDTO.STATUS_CRITICO,
					"Memória RAM",
					String.format(Locale.ROOT, "Uso de memória física crítico (%.1f%%).", ram.getUsoPercent())));
			}
			else if (ram.getUsoPercent() >= RAM_WARN_THRESHOLD) {
				hasWarning = true;
				alertas.add(new AlertaDTO(
					ServerMetricsDTO.STATUS_ATENCAO,
					"Memória RAM",
					String.format(Locale.ROOT, "Uso de memória física elevado (%.1f%%).", ram.getUsoPercent())));
			}
		}

		double cpuSistema = dto.getCpu().getUsoSistemaPercent();
		if (cpuSistema >= CPU_CRIT_THRESHOLD) {
			hasCritical = true;
			alertas.add(new AlertaDTO(
				ServerMetricsDTO.STATUS_CRITICO,
				"CPU",
				String.format(Locale.ROOT, "Carga de CPU do sistema crítica (%.1f%%).", cpuSistema)));
		}
		else if (cpuSistema >= CPU_WARN_THRESHOLD) {
			hasWarning = true;
			alertas.add(new AlertaDTO(
				ServerMetricsDTO.STATUS_ATENCAO,
				"CPU",
				String.format(Locale.ROOT, "Carga de CPU do sistema elevada (%.1f%%).", cpuSistema)));
		}

		int deadlocks = dto.getThreads().getDeadlocks();
		if (deadlocks > 0) {
			hasCritical = true;
			alertas.add(new AlertaDTO(
				ServerMetricsDTO.STATUS_CRITICO,
				"Threads",
				deadlocks + " thread(s) em estado de deadlock detectada(s)."));
		}

		for (DiscoDTO disco : dto.getDiscos()) {
			if (disco.getUsoPercent() >= DISK_CRIT_THRESHOLD) {
				hasCritical = true;
				alertas.add(new AlertaDTO(
					ServerMetricsDTO.STATUS_CRITICO,
					"Armazenamento",
					String.format(
						Locale.ROOT,
						"Disco '%s' com ocupação crítica (%.1f%%).",
						disco.getCaminho(),
						disco.getUsoPercent())));
			}
			else if (disco.getUsoPercent() >= DISK_WARN_THRESHOLD) {
				hasWarning = true;
				alertas.add(new AlertaDTO(
					ServerMetricsDTO.STATUS_ATENCAO,
					"Armazenamento",
					String.format(
						Locale.ROOT,
						"Disco '%s' com ocupação elevada (%.1f%%).",
						disco.getCaminho(),
						disco.getUsoPercent())));
			}
		}

		if (hasCritical) {
			dto.setStatusGeral(ServerMetricsDTO.STATUS_CRITICO);
		}
		else if (hasWarning) {
			dto.setStatusGeral(ServerMetricsDTO.STATUS_ATENCAO);
		}
		else {
			dto.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		}

		dto.setAlertas(alertas);
	}

	public static String formatUptime(long uptimeMs) {
		long totalSeconds = Math.max(0L, uptimeMs / 1000L);
		long days = totalSeconds / 86400L;
		long hours = (totalSeconds % 86400L) / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;

		if (days > 0) {
			return String.format(Locale.ROOT, "%dd %02dh %02dm %02ds", days, hours, minutes, seconds);
		}
		if (hours > 0) {
			return String.format(Locale.ROOT, "%02dh %02dm %02ds", hours, minutes, seconds);
		}
		return String.format(Locale.ROOT, "%02dm %02ds", minutes, seconds);
	}

	protected AmbienteDTO collectAmbiente(String servletServerInfo) {
		AmbienteDTO ambiente = new AmbienteDTO();
		RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();

		ambiente.setHostname(resolveHostname());
		ambiente.setSistemaOperacional(System.getProperty("os.name", "Desconhecido"));
		ambiente.setVersaoSO(System.getProperty("os.version", ""));
		ambiente.setArquitetura(System.getProperty("os.arch", ""));
		ambiente.setJavaVersion(System.getProperty("java.version", ""));
		ambiente.setJavaVendor(System.getProperty("java.vendor", ""));
		ambiente.setJavaVmName(System.getProperty("java.vm.name", ""));

		long uptimeMs = runtimeBean.getUptime();
		ambiente.setUptimeMs(uptimeMs);
		ambiente.setUptimeFormatado(formatUptime(uptimeMs));
		ambiente.setIniciadoEm(Instant.ofEpochMilli(runtimeBean.getStartTime()).toString());

		try {
			String version = ReleaseInfo.getVersion();
			String releaseInfo = ReleaseInfo.getReleaseInfo();
			int buildNumber = ReleaseInfo.getBuildNumber();

			ambiente.setLiferayVersion(version != null ? version : "7.4");
			ambiente.setLiferayReleaseInfo(releaseInfo != null ? releaseInfo : "Liferay Portal");
			ambiente.setLiferayBuildNumber(buildNumber);

			String serverInfo = servletServerInfo;
			if ((serverInfo == null) || serverInfo.trim().isEmpty()) {
				serverInfo = ReleaseInfo.getServerInfo();
			}
			ambiente.setServidorAplicacao(serverInfo != null ? serverInfo : "Apache Tomcat");
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug("Não foi possível consultar ReleaseInfo do Liferay.", throwable);
			}
			ambiente.setLiferayVersion("7.4");
			ambiente.setLiferayReleaseInfo("Liferay Portal");
			ambiente.setServidorAplicacao(
				(servletServerInfo != null && !servletServerInfo.trim().isEmpty())
					? servletServerInfo
					: "JVM Standalone");
		}

		return ambiente;
	}

	protected CpuDTO collectCpu() {
		CpuDTO cpu = new CpuDTO();
		OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();

		cpu.setProcessadoresDisponiveis(osBean.getAvailableProcessors());

		double loadAvg = osBean.getSystemLoadAverage();
		cpu.setLoadAverage(loadAvg >= 0.0 ? round2(loadAvg) : -1.0);

		double systemCpu = readOsDoubleAttribute("CpuLoad", "SystemCpuLoad");
		cpu.setUsoSistemaPercent(toPercentOrNegative(systemCpu));

		double processCpu = readOsDoubleAttribute("ProcessCpuLoad");
		cpu.setUsoJvmPercent(toPercentOrNegative(processCpu));

		return cpu;
	}

	protected MemoriaDTO collectMemoria() {
		MemoriaDTO memoria = new MemoriaDTO();
		MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

		memoria.setHeap(toMemoriaBloco(memoryBean.getHeapMemoryUsage()));
		memoria.setNonHeap(toMemoriaBloco(memoryBean.getNonHeapMemoryUsage()));

		long totalRam = readOsLongAttribute("TotalMemorySize", "TotalPhysicalMemorySize");
		long freeRam = readOsLongAttribute("FreeMemorySize", "FreePhysicalMemorySize");
		memoria.setFisica(toMemoriaSistema(totalRam, freeRam));

		long totalSwap = readOsLongAttribute("TotalSwapSpaceSize");
		long freeSwap = readOsLongAttribute("FreeSwapSpaceSize");
		memoria.setSwap(toMemoriaSistema(totalSwap, freeSwap));

		List<MemoriaPoolDTO> pools = new ArrayList<>();
		for (MemoryPoolMXBean poolBean : ManagementFactory.getMemoryPoolMXBeans()) {
			MemoryUsage usage = poolBean.getUsage();
			if (usage == null) {
				continue;
			}
			MemoriaPoolDTO poolDTO = new MemoriaPoolDTO();
			poolDTO.setNome(poolBean.getName());
			poolDTO.setTipo(poolBean.getType() != null ? poolBean.getType().name() : "");
			poolDTO.setUsadoBytes(Math.max(0L, usage.getUsed()));
			poolDTO.setComprometidoBytes(Math.max(0L, usage.getCommitted()));
			poolDTO.setMaximoBytes(usage.getMax());
			long referencia = usage.getMax() > 0L ? usage.getMax() : usage.getCommitted();
			poolDTO.setUsoPercent(calculatePercent(usage.getUsed(), referencia));
			pools.add(poolDTO);
		}
		memoria.setPools(pools);

		return memoria;
	}

	protected ThreadsDTO collectThreads() {
		ThreadsDTO threads = new ThreadsDTO();
		ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

		threads.setAtivas(threadBean.getThreadCount());
		threads.setPico(threadBean.getPeakThreadCount());
		threads.setDaemon(threadBean.getDaemonThreadCount());
		threads.setTotalIniciadas(threadBean.getTotalStartedThreadCount());

		long[] deadlocked = threadBean.findDeadlockedThreads();
		threads.setDeadlocks(deadlocked != null ? deadlocked.length : 0);

		Map<String, Integer> estados = new LinkedHashMap<>();
		for (Thread.State state : Thread.State.values()) {
			estados.put(state.name(), 0);
		}

		long[] allIds = threadBean.getAllThreadIds();
		if (allIds != null && allIds.length > 0) {
			ThreadInfo[] infos = threadBean.getThreadInfo(allIds, 0);
			if (infos != null) {
				for (ThreadInfo info : infos) {
					if (info != null && info.getThreadState() != null) {
						String stateName = info.getThreadState().name();
						estados.put(stateName, estados.getOrDefault(stateName, 0) + 1);
					}
				}
			}
		}

		threads.setPorEstado(estados);
		return threads;
	}

	protected ClassesDTO collectClasses() {
		ClassesDTO classes = new ClassesDTO();
		ClassLoadingMXBean classBean = ManagementFactory.getClassLoadingMXBean();

		classes.setCarregadas(classBean.getLoadedClassCount());
		classes.setTotalCarregadas(classBean.getTotalLoadedClassCount());
		classes.setDescarregadas(classBean.getUnloadedClassCount());

		return classes;
	}

	protected RequisicoesDTO collectRequisicoes() {
		RequisicoesDTO dto = new RequisicoesDTO();
		long nowMs = System.currentTimeMillis();
		RequestMetricsTracker.Snapshot filterSnapshot = _requestTracker.snapshotAt(nowMs);

		long tomcatRequests = 0L;
		long tomcatErrors = 0L;
		long tomcatProcessingTimeMs = 0L;
		long tomcatBytesSent = 0L;
		long tomcatBytesReceived = 0L;
		int tomcatThreadsBusy = 0;
		int tomcatConnectorsCount = 0;
		boolean tomcatDisponivel = false;

		try {
			ObjectName grpPattern = new ObjectName(_TOMCAT_GRP_QUERY);
			ObjectName poolPattern = new ObjectName(_TOMCAT_THREAD_POOL_QUERY);
			Set<String> seenProcessors = new HashSet<>();
			Set<String> seenPools = new HashSet<>();

			for (MBeanServer server : discoverMBeanServers()) {
				Set<ObjectName> processors = server.queryNames(grpPattern, null);
				if (processors != null && !processors.isEmpty()) {
					for (ObjectName proc : processors) {
						if (seenProcessors.add(proc.getCanonicalName())) {
							tomcatDisponivel = true;
							tomcatConnectorsCount++;
							tomcatRequests += readMBeanLong(server, proc, "requestCount");
							tomcatErrors += readMBeanLong(server, proc, "errorCount");
							tomcatProcessingTimeMs += readMBeanLong(server, proc, "processingTime");
							tomcatBytesSent += readMBeanLong(server, proc, "bytesSent");
							tomcatBytesReceived += readMBeanLong(server, proc, "bytesReceived");
						}
					}
				}

				Set<ObjectName> threadPools = server.queryNames(poolPattern, null);
				if (threadPools != null && !threadPools.isEmpty()) {
					for (ObjectName pool : threadPools) {
						if (seenPools.add(pool.getCanonicalName())) {
							tomcatThreadsBusy += (int) readMBeanLong(server, pool, "currentThreadsBusy");
						}
					}
				}
			}
		}
		catch (Exception exception) {
			if (!_jmxWarningLogged) {
				_jmxWarningLogged = true;
				_log.warn(
					"Não foi possível consultar MBeans JMX do Tomcat para métricas HTTP; usando filtros HTTP.",
					exception);
			}
		}

		TomcatRequestRateTracker.RateSnapshot tomcatRate = tomcatDisponivel
			? _tomcatRateTracker.recordAndCompute(nowMs, tomcatRequests, tomcatProcessingTimeMs)
			: new TomcatRequestRateTracker.RateSnapshot(0L, 0L, 0L, 0.0);

		long totalRequisicoes = Math.max(filterSnapshot.getTotalRequisicoes(), tomcatRequests);
		long totalErros = Math.max(filterSnapshot.getTotalErros(), tomcatErrors);
		long rps = Math.max(filterSnapshot.getRequisicoesPorSegundo(), tomcatRate.getRequisicoesPorSegundo());
		long reqUltimoMinuto = Math.max(
			filterSnapshot.getRequisicoesUltimoMinuto(), tomcatRate.getRequisicoesUltimoMinuto());
		long picoRps = Math.max(
			filterSnapshot.getPicoRequisicoesPorSegundo(), tomcatRate.getPicoRequisicoesPorSegundo());
		int emAndamento = Math.max(filterSnapshot.getEmAndamento(), tomcatThreadsBusy);

		double tempoMedioMs = filterSnapshot.getTotalRequisicoes() > 0 && filterSnapshot.getTempoMedioRespostaMs() > 0.0
			? filterSnapshot.getTempoMedioRespostaMs()
			: tomcatRate.getTempoMedioRespostaMs();

		dto.setTotalRequisicoes(totalRequisicoes);
		dto.setRequisicoesPorSegundo(rps);
		dto.setRequisicoesUltimoMinuto(reqUltimoMinuto);
		dto.setEmAndamento(emAndamento);
		dto.setPicoRequisicoesPorSegundo(picoRps);
		dto.setTotalErros(totalErros);
		dto.setTotalErros4xx(filterSnapshot.getTotalErros4xx());
		dto.setTotalErros5xx(filterSnapshot.getTotalErros5xx());
		dto.setTempoMedioRespostaMs(tempoMedioMs);
		dto.setBytesEnviados(tomcatBytesSent);
		dto.setBytesRecebidos(tomcatBytesReceived);
		dto.setFonte(
			tomcatDisponivel
				? "Tomcat JMX (" + tomcatConnectorsCount + " conector(es)) + Filtro HTTP"
				: "Filtro HTTP (Portal + OSGi)");

		List<ErroHttpDTO> ultimosErrosDto = new ArrayList<>();
		for (RequestMetricsTracker.HttpErrorEntry entry : filterSnapshot.getUltimosErros()) {
			ultimosErrosDto.add(
				new ErroHttpDTO(
					entry.getOcorridoEm(),
					entry.getOcorridoEmEpochMs(),
					entry.getStatus(),
					entry.getMetodo(),
					entry.getUri(),
					entry.getDuracaoMs(),
					entry.getMensagem()));
		}
		dto.setUltimosErros(ultimosErrosDto);

		return dto;
	}

	protected List<MBeanServer> discoverMBeanServers() {
		List<MBeanServer> servers = new ArrayList<>();
		try {
			List<MBeanServer> found = MBeanServerFactory.findMBeanServer(null);
			if (found != null) {
				for (MBeanServer candidate : found) {
					if (candidate != null && !servers.contains(candidate)) {
						servers.add(candidate);
					}
				}
			}
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug("Falha ao enumerar MBeanServers via MBeanServerFactory.", exception);
			}
		}

		MBeanServer platform = ManagementFactory.getPlatformMBeanServer();
		if (platform != null && !servers.contains(platform)) {
			servers.add(platform);
		}
		return servers;
	}

	private long readMBeanLong(MBeanServer server, ObjectName objectName, String attribute) {
		try {
			Object value = server.getAttribute(objectName, attribute);
			if (value instanceof Number) {
				return Math.max(0L, ((Number) value).longValue());
			}
		}
		catch (Exception ignored) {
			// Atributo indisponível neste conector
		}
		return 0L;
	}

	protected List<GarbageCollectorDTO> collectGarbageCollectors() {
		List<GarbageCollectorDTO> collectors = new ArrayList<>();

		for (GarbageCollectorMXBean gcBean : ManagementFactory.getGarbageCollectorMXBeans()) {
			GarbageCollectorDTO dto = new GarbageCollectorDTO();
			dto.setNome(gcBean.getName());

			long count = Math.max(0L, gcBean.getCollectionCount());
			long timeMs = Math.max(0L, gcBean.getCollectionTime());

			dto.setExecucoes(count);
			dto.setTempoTotalMs(timeMs);
			dto.setTempoMedioMs(count > 0 ? round2((double) timeMs / (double) count) : 0.0);

			collectors.add(dto);
		}

		return collectors;
	}

	protected List<DiscoDTO> collectDiscos() {
		List<DiscoDTO> discos = new ArrayList<>();
		File[] roots = File.listRoots();

		if (roots == null) {
			return discos;
		}

		for (File root : roots) {
			try {
				long total = root.getTotalSpace();
				if (total <= 0L) {
					continue;
				}
				long free = Math.max(0L, root.getFreeSpace());
				long usable = Math.max(0L, root.getUsableSpace());
				long used = Math.max(0L, total - free);

				DiscoDTO disco = new DiscoDTO();
				disco.setCaminho(root.getAbsolutePath());
				disco.setTotalBytes(total);
				disco.setLivreBytes(free);
				disco.setDisponivelBytes(usable);
				disco.setUsadoBytes(used);
				disco.setUsoPercent(calculatePercent(used, total));
				discos.add(disco);
			}
			catch (SecurityException securityException) {
				if (_log.isDebugEnabled()) {
					_log.debug("Sem permissão para inspecionar raiz de disco: " + root, securityException);
				}
			}
		}

		return discos;
	}

	private MemoriaBlocoDTO toMemoriaBloco(MemoryUsage usage) {
		MemoriaBlocoDTO bloco = new MemoriaBlocoDTO();
		if (usage == null) {
			return bloco;
		}
		long init = Math.max(0L, usage.getInit());
		long used = Math.max(0L, usage.getUsed());
		long committed = Math.max(0L, usage.getCommitted());
		long max = usage.getMax();
		long reference = max > 0L ? max : committed;

		bloco.setInicialBytes(init);
		bloco.setUsadoBytes(used);
		bloco.setComprometidoBytes(committed);
		bloco.setMaximoBytes(max);
		bloco.setUsoPercent(calculatePercent(used, reference));
		return bloco;
	}

	private MemoriaSistemaDTO toMemoriaSistema(long totalBytes, long freeBytes) {
		MemoriaSistemaDTO sistema = new MemoriaSistemaDTO();
		if (totalBytes <= 0L || freeBytes < 0L) {
			sistema.setDisponivel(false);
			return sistema;
		}
		long usedBytes = Math.max(0L, totalBytes - freeBytes);
		sistema.setDisponivel(true);
		sistema.setTotalBytes(totalBytes);
		sistema.setLivreBytes(freeBytes);
		sistema.setUsadoBytes(usedBytes);
		sistema.setUsoPercent(calculatePercent(usedBytes, totalBytes));
		return sistema;
	}

	private double readOsDoubleAttribute(String... attributeNames) {
		MBeanServer server = ManagementFactory.getPlatformMBeanServer();
		try {
			ObjectName objectName = new ObjectName(_OS_OBJECT_NAME);
			for (String attr : attributeNames) {
				try {
					Object value = server.getAttribute(objectName, attr);
					if (value instanceof Number) {
						double parsed = ((Number) value).doubleValue();
						if (!Double.isNaN(parsed) && parsed >= 0.0) {
							return parsed;
						}
					}
				}
				catch (Exception ignored) {
					// Tenta o próximo nome de atributo compatível com a JVM
				}
			}
		}
		catch (Exception ignored) {
			// Ignora caso o MBean não esteja disponível
		}
		return -1.0;
	}

	private long readOsLongAttribute(String... attributeNames) {
		MBeanServer server = ManagementFactory.getPlatformMBeanServer();
		try {
			ObjectName objectName = new ObjectName(_OS_OBJECT_NAME);
			for (String attr : attributeNames) {
				try {
					Object value = server.getAttribute(objectName, attr);
					if (value instanceof Number) {
						long parsed = ((Number) value).longValue();
						if (parsed >= 0L) {
							return parsed;
						}
					}
				}
				catch (Exception ignored) {
					// Tenta o próximo nome de atributo compatível com a JVM
				}
			}
		}
		catch (Exception ignored) {
			// Ignora caso o MBean não esteja disponível
		}
		return -1L;
	}

	private String resolveHostname() {
		String cached = _cachedHostname;
		if (cached != null && !cached.isEmpty()) {
			return cached;
		}
		String resolved = null;
		try {
			String hostName = InetAddress.getLocalHost().getHostName();
			if (hostName != null && !hostName.trim().isEmpty()) {
				resolved = hostName.trim();
			}
		}
		catch (Exception ignored) {
			// Fallback para variáveis de ambiente
		}
		if (resolved == null) {
			String envHost = System.getenv("COMPUTERNAME");
			if (envHost == null || envHost.trim().isEmpty()) {
				envHost = System.getenv("HOSTNAME");
			}
			resolved = (envHost != null && !envHost.trim().isEmpty()) ? envHost.trim() : "localhost";
		}
		_cachedHostname = resolved;
		return resolved;
	}

	private static double toPercentOrNegative(double ratio) {
		if (Double.isNaN(ratio) || ratio < 0.0) {
			return -1.0;
		}
		double percent = ratio <= 1.0 ? ratio * 100.0 : ratio;
		return round2(Math.min(100.0, Math.max(0.0, percent)));
	}

	public static double calculatePercent(long part, long total) {
		if (total <= 0L || part <= 0L) {
			return 0.0;
		}
		double pct = ((double) part / (double) total) * 100.0;
		return round2(Math.min(100.0, Math.max(0.0, pct)));
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

}
