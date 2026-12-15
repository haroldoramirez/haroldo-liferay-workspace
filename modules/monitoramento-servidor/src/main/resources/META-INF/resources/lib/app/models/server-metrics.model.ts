export type StatusGeral = 'SAUDAVEL' | 'ATENCAO' | 'CRITICO';
export type StatusNo = StatusGeral | 'OFFLINE';

export interface UsuarioAutenticado {
	autenticado: boolean;
	nome: string;
	email: string;
}

export interface PortletConfig {
	obterMetricasUrl: string;
	executarGcUrl: string;
	pageToken: string;
	portletNamespace: string;
	usuario: UsuarioAutenticado;
}

export interface AlertaMetricas {
	nivel: StatusGeral;
	categoria: string;
	mensagem: string;
}

export interface AmbienteMetricas {
	hostname: string;
	sistemaOperacional: string;
	versaoSO: string;
	arquitetura: string;
	javaVersion: string;
	javaVendor: string;
	javaVmName: string;
	liferayVersion: string;
	liferayReleaseInfo: string;
	liferayBuildNumber: number;
	servidorAplicacao: string;
	uptimeMs: number;
	uptimeFormatado: string;
	iniciadoEm: string;
}

export interface CpuMetricas {
	processadoresDisponiveis: number;
	usoSistemaPercent: number;
	usoJvmPercent: number;
	loadAverage: number;
}

export interface MemoriaBlocoMetricas {
	inicialBytes: number;
	usadoBytes: number;
	comprometidoBytes: number;
	maximoBytes: number;
	usoPercent: number;
}

export interface MemoriaSistemaMetricas {
	disponivel: boolean;
	totalBytes: number;
	usadoBytes: number;
	livreBytes: number;
	usoPercent: number;
}

export interface MemoriaPoolMetricas {
	nome: string;
	tipo: string;
	usadoBytes: number;
	comprometidoBytes: number;
	maximoBytes: number;
	usoPercent: number;
}

export interface MemoriaMetricas {
	heap: MemoriaBlocoMetricas;
	nonHeap: MemoriaBlocoMetricas;
	fisica: MemoriaSistemaMetricas;
	swap: MemoriaSistemaMetricas;
	pools: MemoriaPoolMetricas[];
}

export interface ThreadsMetricas {
	ativas: number;
	pico: number;
	daemon: number;
	totalIniciadas: number;
	deadlocks: number;
	porEstado: Record<string, number>;
}

export interface ClassesMetricas {
	carregadas: number;
	totalCarregadas: number;
	descarregadas: number;
}

export interface RequisicoesMetricas {
	totalRequisicoes: number;
	requisicoesPorSegundo: number;
	requisicoesUltimoMinuto: number;
	emAndamento: number;
	picoRequisicoesPorSegundo: number;
	totalErros: number;
	tempoMedioRespostaMs: number;
	bytesEnviados: number;
	bytesRecebidos: number;
	fonte: string;
}

export interface GarbageCollectorMetricas {
	nome: string;
	execucoes: number;
	tempoTotalMs: number;
	tempoMedioMs: number;
}

export interface DiscoMetricas {
	caminho: string;
	totalBytes: number;
	usadoBytes: number;
	livreBytes: number;
	disponivelBytes: number;
	usoPercent: number;
}

export interface ServerMetrics {
	statusGeral: StatusGeral;
	coletadoEm: string;
	coletadoEmEpochMs: number;
	alertas: AlertaMetricas[];
	ambiente: AmbienteMetricas;
	cpu: CpuMetricas;
	memoria: MemoriaMetricas;
	threads: ThreadsMetricas;
	classes: ClassesMetricas;
	requisicoes: RequisicoesMetricas;
	garbageCollectors: GarbageCollectorMetricas[];
	discos: DiscoMetricas[];
}

export interface ResumoClusterMetricas {
	cpuMediaSistemaPercent: number;
	cpuMediaJvmPercent: number;
	heapUsadoTotalBytes: number;
	heapMaximoTotalBytes: number;
	heapUsoMedioPercent: number;
	ramUsadaTotalBytes: number;
	ramTotalBytes: number;
	ramUsoMedioPercent: number;
	threadsAtivasTotal: number;
	deadlocksTotal: number;
	requisicoesTotalCluster: number;
	requisicoesPorSegundoTotal: number;
	requisicoesUltimoMinutoTotal: number;
	requisicoesEmAndamentoTotal: number;
	errosHttpTotal: number;
	tempoMedioRespostaClusterMs: number;
}

export interface NodeSnapshot {
	id: string;
	nome: string;
	url: string;
	local: boolean;
	online: boolean;
	statusGeral: StatusNo;
	latenciaMs: number;
	erro: string;
	metricas?: ServerMetrics;
}

export interface ClusterMetrics {
	modoCluster: boolean;
	statusGeral: StatusGeral;
	coletadoEm: string;
	coletadoEmEpochMs: number;
	totalNos: number;
	nosOnline: number;
	nosOffline: number;
	nosSaudaveis: number;
	nosAtencao: number;
	nosCriticos: number;
	resumoCluster: ResumoClusterMetricas;
	nos: NodeSnapshot[];
}

export interface MetricasApiResponse {
	success: boolean;
	message: string;
	cluster?: ClusterMetrics;
	metricas?: ServerMetrics;
}

export interface GcApiResponse {
	success: boolean;
	nodeId?: string;
	nodeNome?: string;
	message: string;
	heapAntesBytes?: number;
	heapDepoisBytes?: number;
	memoriaLiberadaBytes?: number;
	cluster?: ClusterMetrics;
	metricas?: ServerMetrics;
}

export interface HistoricoPonto {
	rotulo: string;
	cpuSistema: number;
	cpuJvm: number;
	heapPercent: number;
	ramPercent: number;
	threadsAtivas: number;
	requisicoesPorSegundo: number;
	requisicoesEmAndamento: number;
}

export interface SerieGrafico {
	nome: string;
	cor: string;
	valores: number[];
}
