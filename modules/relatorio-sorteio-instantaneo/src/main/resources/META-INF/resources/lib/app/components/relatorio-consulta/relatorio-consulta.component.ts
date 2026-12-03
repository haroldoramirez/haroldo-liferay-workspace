import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import {
	RelatorioSorteioConsultaDTO,
	RelatorioSorteioResponseDTO
} from '../../models/relatorio-sorteio.dto';
import { RelatorioSorteioService } from '../../services/relatorio-sorteio.service';
import {
	apenasDigitos,
	codigoCampanhaValidator,
	dataIsoValidator,
	periodoValidoValidator
} from '../../validators/relatorio-sorteio.validators';

@Component({
	selector: 'app-relatorio-consulta',
	standalone: true,
	imports: [ReactiveFormsModule],
	templateUrl: './relatorio-consulta.component.html',
	styleUrl: './relatorio-consulta.component.css'
})
export class RelatorioConsultaComponent {
	private readonly fb = inject(FormBuilder);
	private readonly relatorioService = inject(RelatorioSorteioService);
	private readonly router = inject(Router);

	readonly consultando = signal(false);
	readonly mensagemSucesso = signal<string | null>(null);
	readonly mensagemErro = signal<string | null>(null);
	readonly hashRequisicao = signal<string | null>(null);
	readonly dadosRetornados = signal<RelatorioSorteioConsultaDTO | null>(null);
	readonly errosBackend = signal<string[]>([]);

	readonly form = this.fb.nonNullable.group(
		{
			codigoCampanha: [
				'',
				[Validators.required, codigoCampanhaValidator()]
			],
			dataInicio: ['', [Validators.required, dataIsoValidator()]],
			dataFim: ['', [Validators.required, dataIsoValidator()]]
		},
		{
			validators: [periodoValidoValidator()]
		}
	);

	onCodigoCampanhaInput(event: Event): void {
		const input = event.target as HTMLInputElement;
		const somenteNumeros = apenasDigitos(input.value);
		this.form.controls.codigoCampanha.setValue(somenteNumeros, {
			emitEvent: false
		});
		input.value = somenteNumeros;
	}

	campoInvalido(campo: keyof typeof this.form.controls): boolean {
		const control = this.form.controls[campo];
		if (control.invalid && (control.dirty || control.touched)) {
			return true;
		}
		if (
			campo === 'dataFim' &&
			this.form.errors?.['dataFimAnteriorInicio'] &&
			(control.dirty || control.touched)
		) {
			return true;
		}
		return false;
	}

	obterErroCampo(campo: keyof typeof this.form.controls): string | null {
		const control = this.form.controls[campo];
		if (!control.dirty && !control.touched) {
			return null;
		}

		const errors = control.errors;
		if (errors) {
			if (errors['required']) {
				return 'Este campo é obrigatório.';
			}
			if (errors['codigoLongo']) {
				return 'Informe no máximo 50 dígitos.';
			}
			if (errors['codigoInvalido']) {
				return 'Informe apenas números no Código da Campanha.';
			}
			if (errors['dataInvalida']) {
				return 'Informe uma data válida.';
			}
			return 'Valor inválido.';
		}

		if (
			campo === 'dataFim' &&
			this.form.errors?.['dataFimAnteriorInicio']
		) {
			return 'A Data do Fim não pode ser anterior à Data de Início.';
		}

		return null;
	}

	onSubmit(): void {
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.hashRequisicao.set(null);
		this.dadosRetornados.set(null);
		this.errosBackend.set([]);

		if (this.form.invalid) {
			this.form.markAllAsTouched();
			return;
		}

		const raw = this.form.getRawValue();
		const dto: RelatorioSorteioConsultaDTO = {
			codigoCampanha: apenasDigitos(raw.codigoCampanha),
			dataInicio: raw.dataInicio,
			dataFim: raw.dataFim
		};

		this.consultando.set(true);

		this.relatorioService.consultarRelatorio(dto).subscribe({
			next: (response: RelatorioSorteioResponseDTO) => {
				this.consultando.set(false);
				const hashGerado = response.dados?.hash ?? response.hash ?? null;
				if (hashGerado) {
					this.hashRequisicao.set(hashGerado);
				}

				if (response.success) {
					const dadosComHash: RelatorioSorteioConsultaDTO = {
						...(response.dados ?? dto),
						...(hashGerado ? { hash: hashGerado } : {})
					};
					this.dadosRetornados.set(dadosComHash);

					if (response.campanha) {
						this.relatorioService.definirResultadoConsulta({
							filtro: dadosComHash,
							campanha: response.campanha,
							...(hashGerado ? { hash: hashGerado } : {}),
							message: response.message
						});
						this.router.navigate(['/detalhes']);
						return;
					}

					this.mensagemSucesso.set(
						response.message || 'Consulta realizada com sucesso!'
					);
				} else {
					this.mensagemErro.set(
						response.message ||
							'Não foi possível realizar a consulta do relatório.'
					);
					if (response.errors) {
						this.errosBackend.set(Object.values(response.errors));
					}
				}
			},
			error: (err: HttpErrorResponse | Error) => {
				this.consultando.set(false);
				const hashErro =
					err instanceof HttpErrorResponse
						? (err.error?.dados?.hash ?? err.error?.hash ?? null)
						: null;
				if (hashErro) {
					this.hashRequisicao.set(hashErro);
				}

				if (err instanceof HttpErrorResponse && err.error?.message) {
					this.mensagemErro.set(err.error.message);
					if (err.error?.errors && typeof err.error.errors === 'object') {
						this.errosBackend.set(
							Object.values(err.error.errors) as string[]
						);
					}
				} else {
					this.mensagemErro.set(
						err.message ||
							'Erro ao realizar a consulta no servidor.'
					);
				}
			}
		});
	}

	limpar(): void {
		this.form.reset();
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.hashRequisicao.set(null);
		this.dadosRetornados.set(null);
		this.errosBackend.set([]);
	}
}
