import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { NodeSnapshot, SerieGrafico } from '../../models/server-metrics.model';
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

type FiltroNos = 'TODOS' | 'ONLINE' | 'ALERTA' | 'OFFLINE';

@Component({
	selector: 'app-visao-cluster',
	standalone: true,
	imports: [GraficoLinhaComponent, ModalErrosNoComponent],
	templateUrl: './visao-cluster.component.html',
	styleUrl: './visao-cluster.component.css'
})
export class VisaoClusterComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);
	private readonly router = inject(Router);

	readonly cluster = this.monitoramentoService.cluster;
	readonly historicoCluster = this.monitoramentoService.historicoCluster;
	readonly carregando = this.monitoramentoService.carregando;
	readonly filtroAtivo = signal<FiltroNos>('TODOS');
	readonly noModalErrosId = signal<string | null>(null);

	readonly noModalErros = computed<NodeSnapshot | null>(() => {
		const id = this.noModalErrosId();
		if (!id) {
			return null;
		}
		return this.cluster()?.nos.find((n) => n.id === id) ?? null;
	});

	readonly nosFiltrados = computed<NodeSnapshot[]>(() => {
		const lista = this.cluster()?.nos ?? [];
		const filtro = this.filtroAtivo();
		if (filtro === 'ONLINE') {
			return lista.filter((n) => n.online);
		}
		if (filtro === 'OFFLINE') {
			return lista.filter((n) => !n.online);
		}
		if (filtro === 'ALERTA') {
			return lista.filter((n) => n.statusGeral !== 'SAUDAVEL');
		}
		return lista;
	});

	readonly rotulosHistorico = computed(() =>
		this.historicoCluster().map((p) => p.rotulo)
	);

	readonly seriesRequisicoesCluster = computed<SerieGrafico[]>(() => {
		const pontos = this.historicoCluster();
		return [
			{
				nome: 'Req/s Total (Cluster)',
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

	readonly seriesRecursosCluster = computed<SerieGrafico[]>(() => {
		const pontos = this.historicoCluster();
		return [
			{
				nome: 'CPU Média',
				cor: '#7c3aed',
				valores: pontos.map((p) => p.cpuSistema)
			},
			{
				nome: 'Heap Média',
				cor: '#059669',
				valores: pontos.map((p) => p.heapPercent)
			}
		];
	});

	readonly formatarBytes = formatarBytes;
	readonly formatarPercentual = formatarPercentual;
	readonly formatarNumeroCompacto = formatarNumeroCompacto;
	readonly formatarRps = formatarRps;
	readonly limitarPercentual = limitarPercentual;
	readonly nivelPorPercentual = nivelPorPercentual;
	readonly classeTextoPorNivel = classeTextoPorNivel;
	readonly classeBarraPorNivel = classeBarraPorNivel;
	readonly classeBadgePorStatus = classeBadgePorStatus;

	definirFiltro(filtro: FiltroNos): void {
		this.filtroAtivo.set(filtro);
	}

	inspecionarNo(nodeId: string): void {
		this.monitoramentoService.selecionarNo(nodeId);
		this.router.navigate(['/no']);
	}

	abrirModalErros(nodeId: string): void {
		this.noModalErrosId.set(nodeId);
	}

	fecharModalErros(): void {
		this.noModalErrosId.set(null);
	}

	labelStatus(status: string): string {
		if (status === 'CRITICO') {
			return 'Crítico';
		}
		if (status === 'ATENCAO') {
			return 'Atenção';
		}
		if (status === 'OFFLINE') {
			return 'Offline';
		}
		return 'Saudável';
	}
}
