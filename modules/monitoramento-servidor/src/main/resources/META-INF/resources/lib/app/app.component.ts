import { Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Subscription } from 'rxjs';
import { UsuarioAutenticadoComponent } from './components/usuario-autenticado/usuario-autenticado.component';
import { MonitoramentoService } from './services/monitoramento.service';
import { PORTLET_CONFIG } from './tokens/portlet-config.token';
import { formatarRps } from './utils/formatters.util';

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
	private readonly portletConfig = inject(PORTLET_CONFIG);

	private timerId: ReturnType<typeof setTimeout> | null = null;
	private currentRequestSub: Subscription | null = null;
	private destroyed = false;

	readonly autenticado = computed(() =>
		Boolean(this.portletConfig.usuario?.autenticado)
	);
	readonly cluster = this.monitoramentoService.cluster;
	readonly metricas = this.monitoramentoService.metricas;
	readonly carregando = this.monitoramentoService.carregando;
	readonly erro = this.monitoramentoService.erro;
	readonly latenciaMs = this.monitoramentoService.latenciaMs;
	readonly ultimaAtualizacao = this.monitoramentoService.ultimaAtualizacao;
	readonly totalColetas = this.monitoramentoService.totalColetas;
	readonly autoRefreshAtivo = this.monitoramentoService.autoRefreshAtivo;
	readonly intervaloMs = this.monitoramentoService.intervaloMs;

	readonly formatarRps = formatarRps;

	readonly opcoesIntervalo = [
		{ valor: 2000, rotulo: '2s' },
		{ valor: 5000, rotulo: '5s' },
		{ valor: 10000, rotulo: '10s' },
		{ valor: 30000, rotulo: '30s' }
	];

	readonly statusLabel = computed(() => {
		const status = this.cluster()?.statusGeral ?? this.metricas()?.statusGeral;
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
		const status = this.cluster()?.statusGeral ?? this.metricas()?.statusGeral;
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
		this.destroyed = false;
		if (this.autenticado()) {
			this.executarColeta(true);
		}
	}

	ngOnDestroy(): void {
		this.destroyed = true;
		this.pararTimer();
		this.cancelarRequisicaoEmAndamento();
	}

	atualizarAgora(): void {
		this.executarColeta(true);
	}

	alternarAutoRefresh(): void {
		this.monitoramentoService.alternarAutoRefresh();
		if (this.autoRefreshAtivo()) {
			this.agendarProximaColeta();
		} else {
			this.pararTimer();
		}
	}

	alterarIntervalo(event: Event): void {
		const target = event.target as HTMLSelectElement | null;
		const novoIntervalo = Number(target?.value);
		if (Number.isFinite(novoIntervalo) && novoIntervalo >= 1000) {
			this.monitoramentoService.definirIntervaloMs(novoIntervalo);
			if (this.autoRefreshAtivo()) {
				this.agendarProximaColeta();
			}
		}
	}

	private executarColeta(forcar: boolean): void {
		if (this.destroyed || !this.autenticado()) {
			return;
		}

		if (forcar) {
			this.pararTimer();
			this.cancelarRequisicaoEmAndamento();
		} else if (this.carregando()) {
			return;
		}

		const sub = this.monitoramentoService.carregarMetricas().subscribe({
			next: () => {
				if (this.currentRequestSub === sub) {
					this.currentRequestSub = null;
				}
				this.agendarProximaColeta();
			},
			error: () => {
				if (this.currentRequestSub === sub) {
					this.currentRequestSub = null;
				}
				this.agendarProximaColeta();
			}
		});

		this.currentRequestSub = sub;
	}

	private agendarProximaColeta(): void {
		this.pararTimer();
		if (this.destroyed || !this.autoRefreshAtivo()) {
			return;
		}
		this.timerId = setTimeout(() => {
			this.timerId = null;
			this.executarColeta(false);
		}, this.intervaloMs());
	}

	private cancelarRequisicaoEmAndamento(): void {
		if (this.currentRequestSub) {
			this.currentRequestSub.unsubscribe();
			this.currentRequestSub = null;
		}
	}

	private pararTimer(): void {
		if (this.timerId !== null) {
			clearTimeout(this.timerId);
			this.timerId = null;
		}
	}
}
