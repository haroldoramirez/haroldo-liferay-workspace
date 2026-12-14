export type StatusGeral = 'SAUDAVEL' | 'ATENCAO' | 'CRITICO';

export interface UsuarioAutenticado {
	autenticado: boolean;
	nome: string;
	email: string;
}

export interface PortletConfig {
	obterMetricasUrl: string;
	executarGcUrl: string;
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
	garbageCollectors: GarbageCollectorMetricas[];
	discos: DiscoMetricas[];
}

export interface MetricasApiResponse {
	success: boolean;
	message: string;
	metricas?: ServerMetrics;
}

export interface GcApiResponse {
	success: boolean;
	message: string;
	heapAntesBytes?: number;
	heapDepoisBytes?: number;
	memoriaLiberadaBytes?: number;
	metricas?: ServerMetrics;
}

export interface HistoricoPonto {
	rotulo: string;
	cpuSistema: number;
	cpuJvm: number;
	heapPercent: number;
	ramPercent: number;
	threadsAtivas: number;
}

export interface SerieGrafico {
	nome: string;
	cor: string;
	valores: number[];
}
