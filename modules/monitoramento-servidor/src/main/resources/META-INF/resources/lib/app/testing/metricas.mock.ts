import { ServerMetrics } from '../models/server-metrics.model';

export function criarMetricasMock(overrides?: Partial<ServerMetrics>): ServerMetrics {
	return {
		statusGeral: 'SAUDAVEL',
		coletadoEm: '2026-12-14T12:30:00Z',
		coletadoEmEpochMs: 1797251400000,
		alertas: [],
		ambiente: {
			hostname: 'srv-liferay-01',
			sistemaOperacional: 'Linux',
			versaoSO: '6.8',
			arquitetura: 'amd64',
			javaVersion: '21.0.12',
			javaVendor: 'Eclipse Adoptium',
			javaVmName: 'OpenJDK 64-Bit Server VM',
			liferayVersion: '7.4.3.132',
			liferayReleaseInfo: 'Liferay Community Edition Portal 7.4.3.132 CE GA132',
			liferayBuildNumber: 7413,
			servidorAplicacao: 'Apache Tomcat/9.0.90',
			uptimeMs: 3661000,
			uptimeFormatado: '01h 01m 01s',
			iniciadoEm: '2026-12-14T11:28:59Z'
		},
		cpu: {
			processadoresDisponiveis: 8,
			usoSistemaPercent: 32.5,
			usoJvmPercent: 14.2,
			loadAverage: 1.45
		},
		memoria: {
			heap: {
				inicialBytes: 536870912,
				usadoBytes: 1073741824,
				comprometidoBytes: 1610612736,
				maximoBytes: 2147483648,
				usoPercent: 50.0
			},
			nonHeap: {
				inicialBytes: 134217728,
				usadoBytes: 268435456,
				comprometidoBytes: 301989888,
				maximoBytes: -1,
				usoPercent: 88.89
			},
			fisica: {
				disponivel: true,
				totalBytes: 17179869184,
				usadoBytes: 8589934592,
				livreBytes: 8589934592,
				usoPercent: 50.0
			},
			swap: {
				disponivel: true,
				totalBytes: 4294967296,
				usadoBytes: 536870912,
				livreBytes: 3758096384,
				usoPercent: 12.5
			},
			pools: [
				{
					nome: 'G1 Old Gen',
					tipo: 'HEAP',
					usadoBytes: 800000000,
					comprometidoBytes: 1000000000,
					maximoBytes: 2000000000,
					usoPercent: 40.0
				},
				{
					nome: 'Metaspace',
					tipo: 'NON_HEAP',
					usadoBytes: 150000000,
					comprometidoBytes: 180000000,
					maximoBytes: -1,
					usoPercent: 83.3
				}
			]
		},
		threads: {
			ativas: 84,
			pico: 112,
			daemon: 60,
			totalIniciadas: 420,
			deadlocks: 0,
			porEstado: {
				RUNNABLE: 24,
				WAITING: 40,
				TIMED_WAITING: 18,
				BLOCKED: 2
			}
		},
		classes: {
			carregadas: 18500,
			totalCarregadas: 19100,
			descarregadas: 600
		},
		garbageCollectors: [
			{
				nome: 'G1 Young Generation',
				execucoes: 28,
				tempoTotalMs: 310,
				tempoMedioMs: 11.07
			}
		],
		discos: [
			{
				caminho: '/',
				totalBytes: 250000000000,
				usadoBytes: 100000000000,
				livreBytes: 150000000000,
				disponivelBytes: 145000000000,
				usoPercent: 40.0
			}
		],
		...overrides
	};
}
