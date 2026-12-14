import { Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { UsuarioAutenticadoComponent } from './components/usuario-autenticado/usuario-autenticado.component';
import { MonitoramentoService } from './services/monitoramento.service';

@Component({
	selector: 'app-monitoramento-servidor',
	standalone: true,
	imports: [
		RouterOutlet,
		RouterLink,
		RouterLinkActive,
		UsuarioAutenticadoComponent
	],
	templateUrl: './app.component.html',
	styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy {
	private readonly monitoramentoService = inject(MonitoramentoService);

	private timerId: ReturnType<typeof setInterval> | null = null;

	readonly metricas = this.monitoramentoService.metricas;
	readonly carregando = this.monitoramentoService.carregando;
	readonly erro = this.monitoramentoService.erro;
	readonly latenciaMs = this.monitoramentoService.latenciaMs;
	readonly ultimaAtualizacao = this.monitoramentoService.ultimaAtualizacao;
	readonly autoRefreshAtivo = this.monitoramentoService.autoRefreshAtivo;
	readonly intervaloMs = this.monitoramentoService.intervaloMs;

	readonly opcoesIntervalo = [
		{ valor: 2000, rotulo: '2s' },
		{ valor: 5000, rotulo: '5s' },
		{ valor: 10000, rotulo: '10s' },
		{ valor: 30000, rotulo: '30s' }
	];

	readonly statusLabel = computed(() => {
		const status = this.metricas()?.statusGeral;
		if (status === 'CRITICO') {
			return 'Crítico';
		}
		if (status === 'ATENCAO') {
			return 'Atenção';
		}
		if (status === 'SAUDAVEL') {
			return 'Saudável';
		}
		return 'Conectando...';
	});

	readonly statusClasse = computed(() => {
		const status = this.metricas()?.statusGeral;
		if (status === 'CRITICO') {
			return 'status-critico';
		}
		if (status === 'ATENCAO') {
			return 'status-atencao';
		}
		if (status === 'SAUDAVEL') {
			return 'status-saudavel';
		}
		return 'status-neutro';
	});

	ngOnInit(): void {
		this.atualizarAgora();
		this.reconfigurarTimer();
	}

	ngOnDestroy(): void {
		this.pararTimer();
	}

	atualizarAgora(): void {
		if (this.carregando()) {
			return;
		}
		this.monitoramentoService.carregarMetricas().subscribe({
			error: () => {
				// Erro tratado pelo estado reativo do serviço
			}
		});
	}

	alternarAutoRefresh(): void {
		this.monitoramentoService.alternarAutoRefresh();
		this.reconfigurarTimer();
	}

	alterarIntervalo(event: Event): void {
		const target = event.target as HTMLSelectElement | null;
		const novoIntervalo = Number(target?.value);
		if (Number.isFinite(novoIntervalo) && novoIntervalo >= 1000) {
			this.monitoramentoService.definirIntervaloMs(novoIntervalo);
			this.reconfigurarTimer();
		}
	}

	private reconfigurarTimer(): void {
		this.pararTimer();
		if (this.autoRefreshAtivo()) {
			this.timerId = setInterval(() => {
				this.atualizarAgora();
			}, this.intervaloMs());
		}
	}

	private pararTimer(): void {
		if (this.timerId !== null) {
			clearInterval(this.timerId);
			this.timerId = null;
		}
	}
}
