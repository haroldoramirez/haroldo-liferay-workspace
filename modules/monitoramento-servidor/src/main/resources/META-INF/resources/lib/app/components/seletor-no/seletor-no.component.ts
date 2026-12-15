import { Component, inject } from '@angular/core';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { formatarRps } from '../../utils/formatters.util';

@Component({
	selector: 'app-seletor-no',
	standalone: true,
	styleUrl: './seletor-no.component.css',
	template: `
		@if (nos().length > 1) {
			<div class="card shadow-sm mb-3" role="region" aria-label="Seleção de nó do cluster">
				<div class="card-body py-2 d-flex flex-wrap align-items-center">
					<span class="small font-weight-bold text-uppercase text-muted mr-3 mb-1">
						Nó monitorado:
					</span>
					<div class="d-flex flex-wrap">
						@for (no of nos(); track no.id) {
							<button
								type="button"
								class="btn btn-sm mr-2 mb-1"
								[class]="classeBotaoNo(no.id, no.statusGeral)"
								(click)="selecionar(no.id)">
								<span>{{ no.nome }}</span>
								@if (no.online && no.metricas) {
									<span class="badge badge-light ml-1">
										{{ formatarRps(no.metricas.requisicoes?.requisicoesPorSegundo) }}
									</span>
								} @else {
									<span class="badge badge-light ml-1">Offline</span>
								}
							</button>
						}
					</div>
				</div>
			</div>
		}
	`
})
export class SeletorNoComponent {
	private readonly monitoramentoService = inject(MonitoramentoService);

	readonly nos = this.monitoramentoService.nos;
	readonly noSelecionado = this.monitoramentoService.noSelecionado;
	readonly formatarRps = formatarRps;

	selecionar(nodeId: string): void {
		this.monitoramentoService.selecionarNo(nodeId);
	}

	classeBotaoNo(nodeId: string, status: string): string {
		const base = 'btn btn-sm mr-2 mb-1 ';
		if (this.noSelecionado()?.id === nodeId) {
			return base + 'btn-primary';
		}
		if (status === 'CRITICO' || status === 'OFFLINE') {
			return base + 'btn-outline-danger';
		}
		if (status === 'ATENCAO') {
			return base + 'btn-outline-warning';
		}
		return base + 'btn-outline-success';
	}
}
