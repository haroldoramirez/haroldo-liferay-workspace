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
import { formatarHorario } from '../utils/formatters.util';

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
		this.cluster.set(clusterSnapshot);
		this.totalColetas.update((n) => n + 1);
		const horario = formatarHorario(clusterSnapshot.coletadoEm);
		this.ultimaAtualizacao.set(horario);

		const selecionadoAtual = this.noSelecionadoId();
		if (
			!selecionadoAtual ||
			!clusterSnapshot.nos.some((no) => no.id === selecionadoAtual)
		) {
			const primeiroOnline =
				clusterSnapshot.nos.find((no) => no.online) ?? clusterSnapshot.nos[0];
			if (primeiroOnline) {
				this.noSelecionadoId.set(primeiroOnline.id);
			}
		}

		const resumo = clusterSnapshot.resumoCluster;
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
			for (const no of clusterSnapshot.nos) {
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
