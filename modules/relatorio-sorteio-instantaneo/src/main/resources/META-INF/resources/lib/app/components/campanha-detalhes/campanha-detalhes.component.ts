import { HttpErrorResponse, HttpResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ExportarGanhadoresDTO } from '../../models/relatorio-sorteio.dto';
import { RelatorioSorteioService } from '../../services/relatorio-sorteio.service';

@Component({
	selector: 'app-campanha-detalhes',
	standalone: true,
	templateUrl: './campanha-detalhes.component.html'
})
export class CampanhaDetalhesComponent {
	private readonly relatorioService = inject(RelatorioSorteioService);
	private readonly router = inject(Router);

	readonly resultado = this.relatorioService.resultadoConsulta;
	readonly campanha = computed(() => this.resultado()?.campanha ?? null);
	readonly filtro = computed(() => this.resultado()?.filtro ?? null);

	readonly exportando = signal(false);
	readonly mensagemExportacaoSucesso = signal<string | null>(null);
	readonly mensagemExportacaoErro = signal<string | null>(null);

	readonly premiosRestantes = computed(() => {
		const dados = this.campanha();
		if (!dados) {
			return 0;
		}
		return Math.max(
			0,
			dados.quantidadeMaximaPremios - dados.quantidadePremiados
		);
	});

	readonly percentualPremiados = computed(() => {
		const dados = this.campanha();
		if (!dados || dados.quantidadeMaximaPremios <= 0) {
			return 0;
		}
		const percentual = Math.round(
			(dados.quantidadePremiados / dados.quantidadeMaximaPremios) * 100
		);
		return Math.min(100, Math.max(0, percentual));
	});

	exportarGanhadores(): void {
		const dados = this.campanha();
		const filtro = this.filtro();

		if (!dados || !filtro) {
			return;
		}

		this.mensagemExportacaoSucesso.set(null);
		this.mensagemExportacaoErro.set(null);
		this.exportando.set(true);

		const payload: ExportarGanhadoresDTO = {
			codigoCampanha: dados.codigo,
			nomeCampanha: dados.nome,
			dataInicio: filtro.dataInicio,
			dataFim: filtro.dataFim,
			quantidadePremiados: dados.quantidadePremiados
		};

		this.relatorioService.exportarGanhadoresXlsx(payload).subscribe({
			next: (response: HttpResponse<Blob>) => {
				this.exportando.set(false);
				const blob = response.body;
				if (!blob) {
					this.mensagemExportacaoErro.set(
						'Arquivo XLSX vazio retornado pelo servidor.'
					);
					return;
				}

				const nomeArquivo = this.extrairNomeArquivo(
					response.headers.get('Content-Disposition'),
					`ganhadores-campanha-${dados.codigo}.xlsx`
				);

				this.baixarArquivo(blob, nomeArquivo);
				this.mensagemExportacaoSucesso.set(
					`Lista de ganhadores exportada com sucesso (${nomeArquivo}).`
				);
			},
			error: (err: HttpErrorResponse | Error) => {
				this.exportando.set(false);
				if (err instanceof HttpErrorResponse && err.status === 401) {
					this.mensagemExportacaoErro.set(
						'Acesso negado. É necessário estar autenticado para exportar os ganhadores.'
					);
					return;
				}
				this.mensagemExportacaoErro.set(
					err.message ||
						'Erro ao exportar a lista de ganhadores em XLSX.'
				);
			}
		});
	}

	voltarParaConsulta(): void {
		this.router.navigate(['/']);
	}

	formatarData(dataIso: string | undefined): string {
		if (!dataIso) {
			return '-';
		}
		const partes = dataIso.split('-');
		if (partes.length !== 3) {
			return dataIso;
		}
		return `${partes[2]}/${partes[1]}/${partes[0]}`;
	}

	protected baixarArquivo(blob: Blob, nomeArquivo: string): void {
		const url = URL.createObjectURL(blob);
		const link = document.createElement('a');
		link.href = url;
		link.download = nomeArquivo;
		document.body.appendChild(link);
		link.click();
		document.body.removeChild(link);
		URL.revokeObjectURL(url);
	}

	private extrairNomeArquivo(
		contentDisposition: string | null,
		fallback: string
	): string {
		if (!contentDisposition) {
			return fallback;
		}
		const match = /filename="?([^";]+)"?/i.exec(contentDisposition);
		return match?.[1]?.trim() || fallback;
	}
}
