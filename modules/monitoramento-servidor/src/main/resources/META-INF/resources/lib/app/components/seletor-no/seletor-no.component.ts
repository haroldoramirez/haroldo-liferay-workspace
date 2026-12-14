import { Component, inject } from '@angular/core';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { formatarRps } from '../../utils/formatters.util';

@Component({
	selector: 'app-seletor-no',
	standalone: true,
	template: `
		@if (nos().length > 1) {
			<div class="seletor-no-bar" role="region" aria-label="Seleção de nó do cluster">
				<span class="seletor-titulo">Nó monitorado:</span>
				<div class="seletor-pills">
					@for (no of nos(); track no.id) {
						<button
							type="button"
							class="no-pill"
							[class.no-ativo]="noSelecionado()?.id === no.id"
							[class]="'no-pill st-' + no.statusGeral.toLowerCase() + (noSelecionado()?.id === no.id ? ' no-ativo' : '')"
							(click)="selecionar(no.id)">
							<span class="no-dot" aria-hidden="true"></span>
							<span class="no-nome">{{ no.nome }}</span>
							@if (no.online && no.metricas) {
								<span class="no-rps">
									{{ formatarRps(no.metricas.requisicoes?.requisicoesPorSegundo) }}
								</span>
							} @else {
								<span class="no-rps">Offline</span>
							}
						</button>
					}
				</div>
			</div>
		}
	`,
	styles: [
		`
		.seletor-no-bar {
			display: flex;
			flex-wrap: wrap;
			align-items: center;
			gap: 10px;
			padding: 12px 16px;
			margin-bottom: 16px;
			background: #ffffff;
			border: 1px solid #e7e7ed;
			border-radius: 10px;
			box-shadow: 0 2px 6px rgba(39, 40, 51, 0.04);
		}
		.seletor-titulo {
			font-size: 0.8rem;
			font-weight: 700;
			text-transform: uppercase;
			letter-spacing: 0.04em;
			color: #6b6c7e;
		}
		.seletor-pills {
			display: flex;
			flex-wrap: wrap;
			gap: 8px;
		}
		.no-pill {
			display: inline-flex;
			align-items: center;
			gap: 6px;
			padding: 6px 11px;
			border-radius: 999px;
			border: 1px solid #d5d7e2;
			background: #f9fafc;
			color: #272833;
			font-size: 0.82rem;
			font-weight: 600;
			cursor: pointer;
			transition: border-color 0.15s ease, background-color 0.15s ease;
		}
		.no-pill:hover {
			border-color: #0b5fff;
			background: #f0f5ff;
		}
		.no-pill.no-ativo {
			background: #0b5fff;
			border-color: #0b5fff;
			color: #ffffff;
		}
		.no-pill.no-ativo .no-rps {
			color: rgba(255, 255, 255, 0.88);
		}
		.no-dot {
			width: 8px;
			height: 8px;
			border-radius: 50%;
			background: #287d3c;
		}
		.no-pill.st-atencao .no-dot {
			background: #e07b00;
		}
		.no-pill.st-critico .no-dot,
		.no-pill.st-offline .no-dot {
			background: #da1414;
		}
		.no-pill.no-ativo .no-dot {
			box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.85);
		}
		.no-rps {
			font-size: 0.74rem;
			font-weight: 500;
			color: #6b6c7e;
			font-variant-numeric: tabular-nums;
		}
		`
	]
})
export class SeletorNoComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);

	readonly nos = this.monitoramentoService.nos;
	readonly noSelecionado = this.monitoramentoService.noSelecionado;
	readonly formatarRps = formatarRps;

	selecionar(nodeId: string): void {
		this.monitoramentoService.selecionarNo(nodeId);
	}
}
