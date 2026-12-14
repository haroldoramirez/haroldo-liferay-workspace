import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, finalize, tap, throwError } from 'rxjs';
import {
	GcApiResponse,
	HistoricoPonto,
	MetricasApiResponse,
	ServerMetrics
} from '../models/server-metrics.model';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { formatarHorario } from '../utils/formatters.util';

const MAX_PONTOS_HISTORICO = 30;

@Injectable({
	providedIn: 'root'
})
export class MonitoramentoService {
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	readonly metricas = signal<ServerMetrics | null>(null);
	readonly historico = signal<HistoricoPonto[]>([]);
	readonly carregando = signal<boolean>(false);
	readonly executandoGc = signal<boolean>(false);
	readonly erro = signal<string | null>(null);
	readonly latenciaMs = signal<number | null>(null);
	readonly ultimaAtualizacao = signal<string>('--:--:--');
	readonly ultimoResultadoGc = signal<GcApiResponse | null>(null);

	readonly autoRefreshAtivo = signal<boolean>(true);
	readonly intervaloMs = signal<number>(5000);

	carregarMetricas(): Observable<MetricasApiResponse> {
		const url = this.portletConfig.obterMetricasUrl;

		if (!url) {
			const mensagem = 'URL do ResourceCommand de métricas não configurada.';
			this.erro.set(mensagem);
			return throwError(() => new Error(mensagem));
		}

		const inicio = Date.now();
		this.carregando.set(true);

		return this.http.get<MetricasApiResponse>(url).pipe(
			tap((response) => {
				const latencia = Math.max(1, Date.now() - inicio);
				this.latenciaMs.set(latencia);

				if (!response?.success || !response.metricas) {
					this.erro.set(
						response?.message || 'Resposta inválida ao consultar métricas do servidor.'
					);
					return;
				}

				this.erro.set(null);
				this.aplicarMetricas(response.metricas);
			}),
			catchError((err) => {
				const mensagem =
					err?.error?.message ||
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

	executarGarbageCollection(): Observable<GcApiResponse> {
		const url = this.portletConfig.executarGcUrl;

		if (!url) {
			const mensagem = 'URL do ResourceCommand de Garbage Collection não configurada.';
			this.erro.set(mensagem);
			return throwError(() => new Error(mensagem));
		}

		const inicio = Date.now();
		this.executandoGc.set(true);
		this.ultimoResultadoGc.set(null);

		return this.http.post<GcApiResponse>(url, {}).pipe(
			tap((response) => {
				const latencia = Math.max(1, Date.now() - inicio);
				this.latenciaMs.set(latencia);
				this.ultimoResultadoGc.set(response);

				if (response?.success && response.metricas) {
					this.erro.set(null);
					this.aplicarMetricas(response.metricas);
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

	private aplicarMetricas(snapshot: ServerMetrics): void {
		this.metricas.set(snapshot);
		const horario = formatarHorario(snapshot.coletadoEm);
		this.ultimaAtualizacao.set(horario);

		const ponto: HistoricoPonto = {
			rotulo: horario,
			cpuSistema: snapshot.cpu.usoSistemaPercent >= 0 ? snapshot.cpu.usoSistemaPercent : 0,
			cpuJvm: snapshot.cpu.usoJvmPercent >= 0 ? snapshot.cpu.usoJvmPercent : 0,
			heapPercent: snapshot.memoria.heap.usoPercent,
			ramPercent: snapshot.memoria.fisica.disponivel
				? snapshot.memoria.fisica.usoPercent
				: 0,
			threadsAtivas: snapshot.threads.ativas
		};

		this.historico.update((lista) => {
			const atualizada = [...lista, ponto];
			if (atualizada.length > MAX_PONTOS_HISTORICO) {
				return atualizada.slice(atualizada.length - MAX_PONTOS_HISTORICO);
			}
			return atualizada;
		});
	}
}
