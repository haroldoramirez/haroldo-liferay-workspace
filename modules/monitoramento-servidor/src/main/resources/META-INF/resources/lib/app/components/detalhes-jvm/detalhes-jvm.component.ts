import { Component, computed, inject } from '@angular/core';
import { MonitoramentoService } from '../../services/monitoramento.service';
import {
	classeBarraPorNivel,
	formatarBytes,
	formatarDataHora,
	formatarPercentual,
	limitarPercentual,
	nivelPorPercentual
} from '../../utils/formatters.util';
import { SeletorNoComponent } from '../seletor-no/seletor-no.component';

interface EstadoThreadItem {
	estado: string;
	quantidade: number;
	percentual: number;
	cor: string;
}

const CORES_ESTADO_THREAD: Record<string, string> = {
	RUNNABLE: '#287d3c',
	WAITING: '#0b5fff',
	TIMED_WAITING: '#7c3aed',
	BLOCKED: '#da1414',
	NEW: '#00a8e8',
	TERMINATED: '#6b6c7e'
};

@Component({
	selector: 'app-detalhes-jvm',
	standalone: true,
	imports: [SeletorNoComponent],
	templateUrl: './detalhes-jvm.component.html',
	styleUrl: './detalhes-jvm.component.css'
})
export class DetalhesJvmComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);

	readonly noSelecionado = this.monitoramentoService.noSelecionado;
	readonly metricas = this.monitoramentoService.metricas;
	readonly executandoGc = this.monitoramentoService.executandoGc;
	readonly ultimoResultadoGc = this.monitoramentoService.ultimoResultadoGc;

	readonly estadosThreads = computed<EstadoThreadItem[]>(() => {
		const m = this.metricas();
		if (!m) {
			return [];
		}
		const mapa = m.threads.porEstado ?? {};
		const entries = Object.entries(mapa);
		const total = Math.max(
			1,
			entries.reduce((acc, [, qtd]) => acc + (qtd || 0), 0)
		);

		return entries
			.map(([estado, quantidade]) => ({
				estado,
				quantidade: quantidade || 0,
				percentual: Math.round(((quantidade || 0) / total) * 1000) / 10,
				cor: CORES_ESTADO_THREAD[estado] ?? '#0b5fff'
			}))
			.sort((a, b) => b.quantidade - a.quantidade);
	});

	readonly totalColetasGc = computed(() =>
		(this.metricas()?.garbageCollectors ?? []).reduce(
			(acc, gc) => acc + gc.execucoes,
			0
		)
	);

	readonly tempoTotalGcMs = computed(() =>
		(this.metricas()?.garbageCollectors ?? []).reduce(
			(acc, gc) => acc + gc.tempoTotalMs,
			0
		)
	);

	readonly formatarBytes = formatarBytes;
	readonly formatarPercentual = formatarPercentual;
	readonly formatarDataHora = formatarDataHora;
	readonly limitarPercentual = limitarPercentual;
	readonly nivelPorPercentual = nivelPorPercentual;
	readonly classeBarraPorNivel = classeBarraPorNivel;

	solicitarGc(): void {
		if (this.executandoGc()) {
			return;
		}
		this.monitoramentoService
			.executarGarbageCollection(this.noSelecionado()?.id)
			.subscribe({
				error: () => {
					// Erro já exposto no sinal erro do serviço
				}
			});
	}

	fecharResultadoGc(): void {
		this.monitoramentoService.limparResultadoGc();
	}
}
