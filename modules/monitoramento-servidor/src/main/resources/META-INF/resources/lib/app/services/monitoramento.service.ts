import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, finalize, tap, throwError, timeout } from 'rxjs';
import {
	ClusterMetrics,
	GcApiResponse,
	HistoricoPonto,
	MetricasApiResponse,
	NodeSnapshot,
	ServerMetrics
} from '../models/server-metrics.model';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { formatarHorario, paraNumeroSeguro } from '../utils/formatters.util';

const MAX_PONTOS_HISTORICO = 30;
const HTTP_TIMEOUT_MS = 15000;

@Injectable({
	providedIn: 'root'
})
export class MonitoramentoService {
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	readonly cluster = signal<ClusterMetrics | null>(null);
	readonly noSelecionadoId = signal<string | null>(null);
	readonly historicoCluster = signal<HistoricoPonto[]>([]);
	readonly historicoPorNo = signal<Record<string, HistoricoPonto[]>>({});

	readonly carregando = signal<boolean>(false);
	readonly executandoGc = signal<boolean>(false);
	readonly erro = signal<string | null>(null);
	readonly latenciaMs = signal<number | null>(null);
	readonly ultimaAtualizacao = signal<string>('--:--:--');
	readonly totalColetas = signal<number>(0);
	readonly ultimoResultadoGc = signal<GcApiResponse | null>(null);

	readonly autoRefreshAtivo = signal<boolean>(true);
	readonly intervaloMs = signal<number>(5000);

	readonly nos = computed<NodeSnapshot[]>(() => this.cluster()?.nos ?? []);

	readonly noSelecionado = computed<NodeSnapshot | null>(() => {
		const lista = this.nos();
		if (lista.length === 0) {
			return null;
		}
		const idAtual = this.noSelecionadoId();
		if (idAtual) {
			const encontrado = lista.find((n) => n.id === idAtual);
			if (encontrado) {
				return encontrado;
			}
		}
		return lista.find((n) => n.online) ?? lista[0];
	});

	readonly metricas = computed<ServerMetrics | null>(
		() => this.noSelecionado()?.metricas ?? null
	);

	readonly historico = computed<HistoricoPonto[]>(() => {
		const no = this.noSelecionado();
		if (!no) {
			return [];
		}
		return this.historicoPorNo()[no.id] ?? [];
	});

	carregarMetricas(): Observable<MetricasApiResponse> {
		const url = this.portletConfig.obterMetricasUrl;

		if (!url) {
			const mensagem = 'URL do ResourceCommand de métricas não configurada.';
			this.erro.set(mensagem);
			return throwError(() => new Error(mensagem));
		}

		const inicio = Date.now();
		this.carregando.set(true);

		const requestUrl = this.appendCacheBuster(url);
		const headers = this.buildSecurityHeaders(true);

		return this.http.get<MetricasApiResponse>(requestUrl, { headers }).pipe(
			timeout(HTTP_TIMEOUT_MS),
			tap((response) => {
				const latencia = Math.max(1, Date.now() - inicio);
				this.latenciaMs.set(latencia);

				if (!response?.success) {
					this.erro.set(
						response?.message || 'Resposta inválida ao consultar métricas do servidor.'
					);
					return;
				}

				if (response.cluster) {
					this.erro.set(null);
					this.aplicarCluster(response.cluster);
					return;
				}

				if (response.metricas) {
					this.erro.set(null);
					this.aplicarCluster(this.criarClusterLocalCompat(response.metricas, latencia));
					return;
				}

				this.erro.set('Nenhuma métrica retornada pelo servidor.');
			}),
			catchError((err) => {
				const mensagem =
					err?.name === 'TimeoutError'
						? 'Tempo limite excedido ao consultar métricas do servidor (15s). Tentando novamente...'
						: err?.error?.message ||
						  err?.message ||
						  'Falha ao consultar as métricas do servidor Liferay.';
				this.erro.set(mensagem);
				return throwError(() => err);
			}),
			finalize(() => {
				this.carregando.set(false);
			})
		);
	}

	executarGarbageCollection(nodeId?: string): Observable<GcApiResponse> {
		const url = this.portletConfig.executarGcUrl;

		if (!url) {
			const mensagem = 'URL do ResourceCommand de Garbage Collection não configurada.';
			this.erro.set(mensagem);
			return throwError(() => new Error(mensagem));
		}

		const targetNodeId = nodeId ?? this.noSelecionado()?.id ?? '';
		const inicio = Date.now();
		this.executandoGc.set(true);
		this.ultimoResultadoGc.set(null);

		const headers = this.buildSecurityHeaders(false);

		return this.http
			.post<GcApiResponse>(url, { nodeId: targetNodeId }, { headers })
			.pipe(
			tap((response) => {
				const latencia = Math.max(1, Date.now() - inicio);
				this.latenciaMs.set(latencia);
				this.ultimoResultadoGc.set(response);

				if (response?.success) {
					this.erro.set(null);
					if (response.cluster) {
						this.aplicarCluster(response.cluster);
					} else if (response.metricas) {
						this.aplicarCluster(this.criarClusterLocalCompat(response.metricas, latencia));
					}
				} else {
					this.erro.set(
						response?.message || 'Não foi possível solicitar Garbage Collection.'
					);
				}
			}),
			catchError((err) => {
				const mensagem =
					err?.error?.message ||
					err?.message ||
					'Erro ao solicitar Garbage Collection no servidor.';
				this.erro.set(mensagem);
				return throwError(() => err);
			}),
			finalize(() => {
				this.executandoGc.set(false);
			})
		);
	}

	selecionarNo(nodeId: string): void {
		this.noSelecionadoId.set(nodeId);
		this.ultimoResultadoGc.set(null);
	}

	alternarAutoRefresh(): void {
		this.autoRefreshAtivo.update((ativo) => !ativo);
	}

	definirIntervaloMs(ms: number): void {
		if (Number.isFinite(ms) && ms >= 1000) {
			this.intervaloMs.set(ms);
		}
	}

	limparResultadoGc(): void {
		this.ultimoResultadoGc.set(null);
	}

	aplicarClusterSnapshot(clusterSnapshot: ClusterMetrics): void {
		this.aplicarCluster(clusterSnapshot);
	}

	private aplicarCluster(clusterSnapshot: ClusterMetrics): void {
		const normalizado = this.normalizarClusterSnapshot(clusterSnapshot);
		this.cluster.set(normalizado);
		this.totalColetas.update((n) => n + 1);
		const horario = formatarHorario(normalizado.coletadoEm);
		this.ultimaAtualizacao.set(horario);

		const selecionadoAtual = this.noSelecionadoId();
		if (
			!selecionadoAtual ||
			!normalizado.nos.some((no) => no.id === selecionadoAtual)
		) {
			const primeiroOnline =
				normalizado.nos.find((no) => no.online) ?? normalizado.nos[0];
			if (primeiroOnline) {
				this.noSelecionadoId.set(primeiroOnline.id);
			}
		}

		const resumo = normalizado.resumoCluster;
		const pontoCluster: HistoricoPonto = {
			rotulo: horario,
			cpuSistema: resumo.cpuMediaSistemaPercent >= 0 ? resumo.cpuMediaSistemaPercent : 0,
			cpuJvm: resumo.cpuMediaJvmPercent >= 0 ? resumo.cpuMediaJvmPercent : 0,
			heapPercent: resumo.heapUsoMedioPercent,
			ramPercent: resumo.ramUsoMedioPercent,
			threadsAtivas: resumo.threadsAtivasTotal,
			requisicoesPorSegundo: resumo.requisicoesPorSegundoTotal,
			requisicoesEmAndamento: resumo.requisicoesEmAndamentoTotal
		};

		this.historicoCluster.update((lista) => this.appendPoint(lista, pontoCluster));

		this.historicoPorNo.update((mapa) => {
			const atualizado: Record<string, HistoricoPonto[]> = { ...mapa };
			for (const no of normalizado.nos) {
				if (!no.online || !no.metricas) {
					continue;
				}
				const m = no.metricas;
				const pontoNo: HistoricoPonto = {
					rotulo: horario,
					cpuSistema: m.cpu.usoSistemaPercent >= 0 ? m.cpu.usoSistemaPercent : 0,
					cpuJvm: m.cpu.usoJvmPercent >= 0 ? m.cpu.usoJvmPercent : 0,
					heapPercent: m.memoria.heap.usoPercent,
					ramPercent: m.memoria.fisica.disponivel ? m.memoria.fisica.usoPercent : 0,
					threadsAtivas: m.threads.ativas,
					requisicoesPorSegundo: m.requisicoes?.requisicoesPorSegundo ?? 0,
					requisicoesEmAndamento: m.requisicoes?.emAndamento ?? 0
				};
				atualizado[no.id] = this.appendPoint(atualizado[no.id] ?? [], pontoNo);
			}
			return atualizado;
		});
	}

	private normalizarClusterSnapshot(clusterSnapshot: ClusterMetrics): ClusterMetrics {
		const nosNormalizados: NodeSnapshot[] = (clusterSnapshot.nos ?? []).map((no) => {
			if (!no.online || !no.metricas) {
				return {
					...no,
					latenciaMs: paraNumeroSeguro(no.latenciaMs, 0)
				};
			}

			const m = no.metricas;
			const req = m.requisicoes;
			const requisicoesNormalizadas = req
				? {
						...req,
						totalRequisicoes: paraNumeroSeguro(req.totalRequisicoes, 0),
						requisicoesPorSegundo: paraNumeroSeguro(req.requisicoesPorSegundo, 0),
						requisicoesUltimoMinuto: paraNumeroSeguro(req.requisicoesUltimoMinuto, 0),
						emAndamento: paraNumeroSeguro(req.emAndamento, 0),
						picoRequisicoesPorSegundo: paraNumeroSeguro(req.picoRequisicoesPorSegundo, 0),
						totalErros: paraNumeroSeguro(req.totalErros, 0),
						tempoMedioRespostaMs: paraNumeroSeguro(req.tempoMedioRespostaMs, 0),
						bytesEnviados: paraNumeroSeguro(req.bytesEnviados, 0),
						bytesRecebidos: paraNumeroSeguro(req.bytesRecebidos, 0)
				  }
				: m.requisicoes;

			return {
				...no,
				latenciaMs: paraNumeroSeguro(no.latenciaMs, 0),
				metricas: {
					...m,
					cpu: {
						...m.cpu,
						processadoresDisponiveis: paraNumeroSeguro(m.cpu.processadoresDisponiveis, 0),
						usoSistemaPercent: paraNumeroSeguro(m.cpu.usoSistemaPercent, -1),
						usoJvmPercent: paraNumeroSeguro(m.cpu.usoJvmPercent, -1),
						loadAverage: paraNumeroSeguro(m.cpu.loadAverage, -1)
					},
					memoria: {
						...m.memoria,
						heap: {
							...m.memoria.heap,
							inicialBytes: paraNumeroSeguro(m.memoria.heap.inicialBytes, 0),
							usadoBytes: paraNumeroSeguro(m.memoria.heap.usadoBytes, 0),
							comprometidoBytes: paraNumeroSeguro(m.memoria.heap.comprometidoBytes, 0),
							maximoBytes: paraNumeroSeguro(m.memoria.heap.maximoBytes, 0),
							usoPercent: paraNumeroSeguro(m.memoria.heap.usoPercent, 0)
						},
						nonHeap: {
							...m.memoria.nonHeap,
							inicialBytes: paraNumeroSeguro(m.memoria.nonHeap.inicialBytes, 0),
							usadoBytes: paraNumeroSeguro(m.memoria.nonHeap.usadoBytes, 0),
							comprometidoBytes: paraNumeroSeguro(m.memoria.nonHeap.comprometidoBytes, 0),
							maximoBytes: paraNumeroSeguro(m.memoria.nonHeap.maximoBytes, 0),
							usoPercent: paraNumeroSeguro(m.memoria.nonHeap.usoPercent, 0)
						},
						fisica: {
							...m.memoria.fisica,
							totalBytes: paraNumeroSeguro(m.memoria.fisica.totalBytes, 0),
							usadoBytes: paraNumeroSeguro(m.memoria.fisica.usadoBytes, 0),
							livreBytes: paraNumeroSeguro(m.memoria.fisica.livreBytes, 0),
							usoPercent: paraNumeroSeguro(m.memoria.fisica.usoPercent, 0)
						},
						swap: {
							...m.memoria.swap,
							totalBytes: paraNumeroSeguro(m.memoria.swap.totalBytes, 0),
							usadoBytes: paraNumeroSeguro(m.memoria.swap.usadoBytes, 0),
							livreBytes: paraNumeroSeguro(m.memoria.swap.livreBytes, 0),
							usoPercent: paraNumeroSeguro(m.memoria.swap.usoPercent, 0)
						}
					},
					threads: {
						...m.threads,
						ativas: paraNumeroSeguro(m.threads.ativas, 0),
						pico: paraNumeroSeguro(m.threads.pico, 0),
						daemon: paraNumeroSeguro(m.threads.daemon, 0),
						totalIniciadas: paraNumeroSeguro(m.threads.totalIniciadas, 0),
						deadlocks: paraNumeroSeguro(m.threads.deadlocks, 0)
					},
					requisicoes: requisicoesNormalizadas
				}
			};
		});

		let somaRpsOnline = 0;
		let somaTotalOnline = 0;
		let somaMinutoOnline = 0;
		let somaAndamentoOnline = 0;
		let somaErrosOnline = 0;
		for (const no of nosNormalizados) {
			if (no.online && no.metricas?.requisicoes) {
				somaRpsOnline += no.metricas.requisicoes.requisicoesPorSegundo;
				somaTotalOnline += no.metricas.requisicoes.totalRequisicoes;
				somaMinutoOnline += no.metricas.requisicoes.requisicoesUltimoMinuto;
				somaAndamentoOnline += no.metricas.requisicoes.emAndamento;
				somaErrosOnline += no.metricas.requisicoes.totalErros;
			}
		}

		const resumo = clusterSnapshot.resumoCluster;
		const rpsResumo = paraNumeroSeguro(resumo?.requisicoesPorSegundoTotal, 0);
		const totalResumo = paraNumeroSeguro(resumo?.requisicoesTotalCluster, 0);
		const minutoResumo = paraNumeroSeguro(resumo?.requisicoesUltimoMinutoTotal, 0);
		const andamentoResumo = paraNumeroSeguro(resumo?.requisicoesEmAndamentoTotal, 0);
		const errosResumo = paraNumeroSeguro(resumo?.errosHttpTotal, 0);

		return {
			...clusterSnapshot,
			totalNos: paraNumeroSeguro(clusterSnapshot.totalNos, nosNormalizados.length),
			nosOnline: paraNumeroSeguro(clusterSnapshot.nosOnline, 0),
			nosOffline: paraNumeroSeguro(clusterSnapshot.nosOffline, 0),
			nosSaudaveis: paraNumeroSeguro(clusterSnapshot.nosSaudaveis, 0),
			nosAtencao: paraNumeroSeguro(clusterSnapshot.nosAtencao, 0),
			nosCriticos: paraNumeroSeguro(clusterSnapshot.nosCriticos, 0),
			resumoCluster: {
				cpuMediaSistemaPercent: paraNumeroSeguro(resumo?.cpuMediaSistemaPercent, -1),
				cpuMediaJvmPercent: paraNumeroSeguro(resumo?.cpuMediaJvmPercent, -1),
				heapUsadoTotalBytes: paraNumeroSeguro(resumo?.heapUsadoTotalBytes, 0),
				heapMaximoTotalBytes: paraNumeroSeguro(resumo?.heapMaximoTotalBytes, 0),
				heapUsoMedioPercent: paraNumeroSeguro(resumo?.heapUsoMedioPercent, 0),
				ramUsadaTotalBytes: paraNumeroSeguro(resumo?.ramUsadaTotalBytes, 0),
				ramTotalBytes: paraNumeroSeguro(resumo?.ramTotalBytes, 0),
				ramUsoMedioPercent: paraNumeroSeguro(resumo?.ramUsoMedioPercent, 0),
				threadsAtivasTotal: paraNumeroSeguro(resumo?.threadsAtivasTotal, 0),
				deadlocksTotal: paraNumeroSeguro(resumo?.deadlocksTotal, 0),
				requisicoesTotalCluster: totalResumo > 0 ? totalResumo : somaTotalOnline,
				requisicoesPorSegundoTotal: rpsResumo > 0 ? rpsResumo : somaRpsOnline,
				requisicoesUltimoMinutoTotal: minutoResumo > 0 ? minutoResumo : somaMinutoOnline,
				requisicoesEmAndamentoTotal: andamentoResumo > 0 ? andamentoResumo : somaAndamentoOnline,
				errosHttpTotal: errosResumo > 0 ? errosResumo : somaErrosOnline,
				tempoMedioRespostaClusterMs: paraNumeroSeguro(resumo?.tempoMedioRespostaClusterMs, 0)
			},
			nos: nosNormalizados
		};
	}

	private buildSecurityHeaders(noCache: boolean): HttpHeaders {
		const rawHeaders: Record<string, string> = {
			'X-Requested-With': 'XMLHttpRequest'
		};

		if (this.portletConfig.pageToken) {
			rawHeaders['X-Monitoramento-Page-Token'] = this.portletConfig.pageToken;
		}

		if (noCache) {
			rawHeaders['Cache-Control'] = 'no-cache, no-store, must-revalidate';
			rawHeaders['Pragma'] = 'no-cache';
		}

		return new HttpHeaders(rawHeaders);
	}

	private appendCacheBuster(url: string): string {
		const separador = url.includes('?') ? '&' : '?';
		return `${url}${separador}_ts=${Date.now()}`;
	}

	private appendPoint(lista: HistoricoPonto[], ponto: HistoricoPonto): HistoricoPonto[] {
		const proxima = [...lista, ponto];
		if (proxima.length > MAX_PONTOS_HISTORICO) {
			return proxima.slice(proxima.length - MAX_PONTOS_HISTORICO);
		}
		return proxima;
	}

	private criarClusterLocalCompat(
		metricas: ServerMetrics,
		latenciaMs: number
	): ClusterMetrics {
		const isCrit = metricas.statusGeral === 'CRITICO';
		const isWarn = metricas.statusGeral === 'ATENCAO';

		return {
			modoCluster: false,
			statusGeral: metricas.statusGeral,
			coletadoEm: metricas.coletadoEm,
			coletadoEmEpochMs: metricas.coletadoEmEpochMs,
			totalNos: 1,
			nosOnline: 1,
			nosOffline: 0,
			nosSaudaveis: !isCrit && !isWarn ? 1 : 0,
			nosAtencao: isWarn ? 1 : 0,
			nosCriticos: isCrit ? 1 : 0,
			resumoCluster: {
				cpuMediaSistemaPercent: metricas.cpu.usoSistemaPercent,
				cpuMediaJvmPercent: metricas.cpu.usoJvmPercent,
				heapUsadoTotalBytes: metricas.memoria.heap.usadoBytes,
				heapMaximoTotalBytes: metricas.memoria.heap.maximoBytes,
				heapUsoMedioPercent: metricas.memoria.heap.usoPercent,
				ramUsadaTotalBytes: metricas.memoria.fisica.usadoBytes,
				ramTotalBytes: metricas.memoria.fisica.totalBytes,
				ramUsoMedioPercent: metricas.memoria.fisica.usoPercent,
				threadsAtivasTotal: metricas.threads.ativas,
				deadlocksTotal: metricas.threads.deadlocks,
				requisicoesTotalCluster: metricas.requisicoes?.totalRequisicoes ?? 0,
				requisicoesPorSegundoTotal: metricas.requisicoes?.requisicoesPorSegundo ?? 0,
				requisicoesUltimoMinutoTotal: metricas.requisicoes?.requisicoesUltimoMinuto ?? 0,
				requisicoesEmAndamentoTotal: metricas.requisicoes?.emAndamento ?? 0,
				errosHttpTotal: metricas.requisicoes?.totalErros ?? 0,
				tempoMedioRespostaClusterMs: metricas.requisicoes?.tempoMedioRespostaMs ?? 0
			},
			nos: [
				{
					id: 'local',
					nome: metricas.ambiente.hostname || 'Servidor Local',
					url: 'local',
					local: true,
					online: true,
					statusGeral: metricas.statusGeral,
					latenciaMs,
					erro: '',
					metricas
				}
			]
		};
	}
}
