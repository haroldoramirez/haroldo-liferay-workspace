import { Component, computed, inject } from '@angular/core';
import { SerieGrafico } from '../../models/server-metrics.model';
import { MonitoramentoService } from '../../services/monitoramento.service';
import {
	formatarBytes,
	formatarPercentual,
	limitarPercentual,
	nivelPorPercentual
} from '../../utils/formatters.util';
import { GraficoLinhaComponent } from '../grafico-linha/grafico-linha.component';

@Component({
	selector: 'app-painel-monitoramento',
	standalone: true,
	imports: [GraficoLinhaComponent],
	templateUrl: './painel-monitoramento.component.html',
	styleUrl: './painel-monitoramento.component.css'
})
export class PainelMonitoramentoComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);

	readonly metricas = this.monitoramentoService.metricas;
	readonly historico = this.monitoramentoService.historico;
	readonly carregando = this.monitoramentoService.carregando;

	readonly rotulosHistorico = computed(() =>
		this.historico().map((ponto) => ponto.rotulo)
	);

	readonly seriesCpu = computed<SerieGrafico[]>(() => {
		const pontos = this.historico();
		return [
			{
				nome: 'CPU Sistema',
				cor: '#0b5fff',
				valores: pontos.map((p) => p.cpuSistema)
			},
			{
				nome: 'CPU JVM',
				cor: '#7c3aed',
				valores: pontos.map((p) => p.cpuJvm)
			}
		];
	});

	readonly seriesMemoria = computed<SerieGrafico[]>(() => {
		const pontos = this.historico();
		return [
			{
				nome: 'Heap JVM',
				cor: '#059669',
				valores: pontos.map((p) => p.heapPercent)
			},
			{
				nome: 'RAM Física',
				cor: '#ea580c',
				valores: pontos.map((p) => p.ramPercent)
			}
		];
	});

	readonly cpuRingCircumference = 2 * Math.PI * 34;

	readonly cpuRingOffset = computed(() => {
		const m = this.metricas();
		const pct = limitarPercentual(m?.cpu.usoSistemaPercent);
		return this.cpuRingCircumference * (1 - pct / 100);
	});

	readonly cpuNivel = computed(() =>
		nivelPorPercentual(this.metricas()?.cpu.usoSistemaPercent, 75, 90)
	);

	readonly heapNivel = computed(() =>
		nivelPorPercentual(this.metricas()?.memoria.heap.usoPercent, 75, 90)
	);

	readonly ramNivel = computed(() =>
		nivelPorPercentual(this.metricas()?.memoria.fisica.usoPercent, 85, 95)
	);

	readonly formatarBytes = formatarBytes;
	readonly formatarPercentual = formatarPercentual;
	readonly limitarPercentual = limitarPercentual;
	readonly nivelPorPercentual = nivelPorPercentual;

	formatarLoadAverage(valor: number | undefined): string {
		if (valor === undefined || valor < 0) {
			return 'N/D';
		}
		return valor.toFixed(2);
	}
}
