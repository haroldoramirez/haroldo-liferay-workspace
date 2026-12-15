import { Component, HostListener, computed, input, output, signal } from '@angular/core';
import { ErroHttpMetricas, NodeSnapshot } from '../../models/server-metrics.model';
import { formatarDataHora, formatarNumeroCompacto } from '../../utils/formatters.util';

type FiltroErroHttp = 'TODOS' | '4XX' | '5XX';

@Component({
	selector: 'app-modal-erros-no',
	standalone: true,
	templateUrl: './modal-erros-no.component.html',
	styleUrl: './modal-erros-no.component.css'
})
export class ModalErrosNoComponent {
	readonly no = input<NodeSnapshot | null>(null);
	readonly fechar = output<void>();

	readonly filtroStatus = signal<FiltroErroHttp>('TODOS');

	readonly formatarDataHora = formatarDataHora;
	readonly formatarNumeroCompacto = formatarNumeroCompacto;

	readonly todosErros = computed<ErroHttpMetricas[]>(
		() => this.no()?.metricas?.requisicoes?.ultimosErros ?? []
	);

	readonly totalErrosAcumulado = computed<number>(
		() => this.no()?.metricas?.requisicoes?.totalErros ?? 0
	);

	readonly qtd4xxNaLista = computed<number>(
		() => this.todosErros().filter((e) => e.status >= 400 && e.status < 500).length
	);

	readonly qtd5xxNaLista = computed<number>(
		() => this.todosErros().filter((e) => e.status >= 500).length
	);

	readonly total4xx = computed<number>(() => {
		const req = this.no()?.metricas?.requisicoes;
		if (req?.totalErros4xx && req.totalErros4xx > 0) {
			return req.totalErros4xx;
		}
		return this.qtd4xxNaLista();
	});

	readonly total5xx = computed<number>(() => {
		const req = this.no()?.metricas?.requisicoes;
		if (req?.totalErros5xx && req.totalErros5xx > 0) {
			return req.totalErros5xx;
		}
		return this.qtd5xxNaLista();
	});

	readonly errosFiltrados = computed<ErroHttpMetricas[]>(() => {
		const lista = this.todosErros();
		const filtro = this.filtroStatus();
		if (filtro === '4XX') {
			return lista.filter((e) => e.status >= 400 && e.status < 500);
		}
		if (filtro === '5XX') {
			return lista.filter((e) => e.status >= 500);
		}
		return lista;
	});

	definirFiltro(filtro: FiltroErroHttp): void {
		this.filtroStatus.set(filtro);
	}

	fecharModal(): void {
		this.filtroStatus.set('TODOS');
		this.fechar.emit();
	}

	aoClicarBackdrop(event: MouseEvent): void {
		if (event.target === event.currentTarget) {
			this.fecharModal();
		}
	}

	@HostListener('document:keydown.escape')
	aoPressionarEscape(): void {
		if (this.no()) {
			this.fecharModal();
		}
	}

	classeBadgeStatus(status: number): string {
		return status >= 500 ? 'badge-danger' : 'badge-warning';
	}
}
