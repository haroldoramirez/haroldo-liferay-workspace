import { Component, computed, inject, signal } from '@angular/core';
import { SerieGrafico } from '../../models/server-metrics.model';
import { MonitoramentoService } from '../../services/monitoramento.service';
import {
	classeBadgePorStatus,
	classeBarraPorNivel,
	classeTextoPorNivel,
	formatarBytes,
	formatarNumeroCompacto,
	formatarPercentual,
	formatarRps,
	limitarPercentual,
	nivelPorPercentual
} from '../../utils/formatters.util';
import { GraficoLinhaComponent } from '../grafico-linha/grafico-linha.component';
import { ModalErrosNoComponent } from '../modal-erros-no/modal-erros-no.component';
import { SeletorNoComponent } from '../seletor-no/seletor-no.component';

@Component({
	selector: 'app-painel-monitoramento',
	standalone: true,
	imports: [GraficoLinhaComponent, ModalErrosNoComponent, SeletorNoComponent],
	templateUrl: './painel-monitoramento.component.html',
	styleUrl: './painel-monitoramento.component.css'
})
export class PainelMonitoramentoComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);

	readonly noSelecionado = this.monitoramentoService.noSelecionado;
	readonly metricas = this.monitoramentoService.metricas;
	readonly historico = this.monitoramentoService.historico;
	readonly carregando = this.monitoramentoService.carregando;
	readonly modalErrosAberta = signal<boolean>(false);

	readonly noModalErros = computed(() =>
		this.modalErrosAberta() ? this.noSelecionado() : null
	);

	readonly rotulosHistorico = computed(() =>
		this.historico().map((ponto) => ponto.rotulo)
	);

	readonly seriesRequisicoes = computed<SerieGrafico[]>(() => {
		const pontos = this.historico();
		return [
			{
				nome: 'Req/s',
				cor: '#0b5fff',
				valores: pontos.map((p) => p.requisicoesPorSegundo)
			},
			{
				nome: 'Em andamento',
				cor: '#00a8e8',
				valores: pontos.map((p) => p.requisicoesEmAndamento)
			}
		];
	});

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
	readonly formatarNumeroCompacto = formatarNumeroCompacto;
	readonly formatarRps = formatarRps;
	readonly limitarPercentual = limitarPercentual;
	readonly nivelPorPercentual = nivelPorPercentual;
	readonly classeTextoPorNivel = classeTextoPorNivel;
	readonly classeBarraPorNivel = classeBarraPorNivel;
	readonly classeBadgePorStatus = classeBadgePorStatus;

	readonly cpuRingStroke = computed(() => {
		const nivel = this.cpuNivel();
		if (nivel === 'critico') {
			return '#da1414';
		}
		if (nivel === 'atencao') {
			return '#e07b00';
		}
		return '#0b5fff';
	});

	abrirModalErros(): void {
		this.modalErrosAberta.set(true);
	}

	fecharModalErros(): void {
		this.modalErrosAberta.set(false);
	}

	formatarLoadAverage(valor: number | undefined): string {
		if (valor === undefined || valor < 0) {
			return 'N/D';
		}
		return valor.toFixed(2);
	}
}
