import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import {
	CadastroDTO,
	CadastroResponseDTO,
	EstadoDTO,
	EstadosResponseDTO
} from '../../models/cadastro.dto';
import { CadastroService } from '../../services/cadastro.service';
import {
	apenasDigitos,
	cpfCnpjValidator,
	dataNascimentoValidator,
	formatarCpfCnpj,
	formatarTelefone,
	nomeRazaoSocialValidator,
	telefoneValidator
} from '../../validators/cadastro.validators';

@Component({
	selector: 'app-cadastro-form',
	standalone: true,
	imports: [ReactiveFormsModule],
	templateUrl: './cadastro-form.component.html',
	styleUrl: './cadastro-form.component.css'
})
export class CadastroFormComponent implements OnInit {
	private readonly fb = inject(FormBuilder);
	private readonly cadastroService = inject(CadastroService);
	private readonly router = inject(Router);

	readonly enviando = signal(false);
	readonly mensagemSucesso = signal<string | null>(null);
	readonly mensagemErro = signal<string | null>(null);
	readonly hashRequisicao = signal<string | null>(null);
	readonly dadosRetornados = signal<CadastroDTO | null>(null);
	readonly dataMaxima = new Date().toISOString().split('T')[0];

	readonly estados = signal<EstadoDTO[]>([]);
	readonly carregandoEstados = signal(false);
	readonly erroEstados = signal<string | null>(null);

	readonly form = this.fb.nonNullable.group({
		nomeRazaoSocial: ['', [Validators.required, nomeRazaoSocialValidator()]],
		telefone: ['', [Validators.required, telefoneValidator()]],
		cpfCnpj: ['', [Validators.required, cpfCnpjValidator()]],
		dataNascimento: ['', [Validators.required, dataNascimentoValidator()]],
		estado: ['', [Validators.required]]
	});

	ngOnInit(): void {
		this.carregarEstados();
	}

	carregarEstados(): void {
		this.carregandoEstados.set(true);
		this.erroEstados.set(null);

		this.cadastroService.obterEstados().subscribe({
			next: (response: EstadosResponseDTO) => {
				this.carregandoEstados.set(false);
				if (response.success && Array.isArray(response.estados)) {
					this.estados.set(response.estados);
				} else {
					this.estados.set([]);
					this.erroEstados.set(
						response.message ||
							'Não foi possível carregar a lista de estados brasileiros.'
					);
				}
			},
			error: (err: HttpErrorResponse | Error) => {
				this.carregandoEstados.set(false);
				this.estados.set([]);
				if (err instanceof HttpErrorResponse && err.error?.message) {
					this.erroEstados.set(err.error.message);
				} else {
					this.erroEstados.set(
						err.message ||
							'Erro ao acessar o serviço de estados brasileiros.'
					);
				}
			}
		});
	}

	onTelefoneInput(event: Event): void {
		const input = event.target as HTMLInputElement;
		const formatado = formatarTelefone(input.value);
		this.form.controls.telefone.setValue(formatado, { emitEvent: false });
		input.value = formatado;
	}

	onCpfCnpjInput(event: Event): void {
		const input = event.target as HTMLInputElement;
		const formatado = formatarCpfCnpj(input.value);
		this.form.controls.cpfCnpj.setValue(formatado, { emitEvent: false });
		input.value = formatado;
	}

	campoInvalido(campo: keyof typeof this.form.controls): boolean {
		const control = this.form.controls[campo];
		return control.invalid && (control.dirty || control.touched);
	}

	obterErroCampo(campo: keyof typeof this.form.controls): string | null {
		const control = this.form.controls[campo];
		if (!control.invalid || (!control.dirty && !control.touched)) {
			return null;
		}

		const errors = control.errors;
		if (!errors) {
			return null;
		}

		if (errors['required']) {
			return 'Este campo é obrigatório.';
		}
		if (errors['nomeCurto']) {
			return 'Informe pelo menos 3 caracteres.';
		}
		if (errors['nomeLongo']) {
			return 'Informe no máximo 150 caracteres.';
		}
		if (errors['telefoneInvalido']) {
			return 'Informe um telefone válido com DDD (10 ou 11 dígitos).';
		}
		if (errors['cpfCnpjIncompleto']) {
			return 'Informe um CPF (11 dígitos) ou CNPJ (14 dígitos).';
		}
		if (errors['cpfInvalido']) {
			return 'CPF inválido. Verifique os dígitos informados.';
		}
		if (errors['cnpjInvalido']) {
			return 'CNPJ inválido. Verifique os dígitos informados.';
		}
		if (errors['dataInvalida']) {
			return 'Informe uma data de nascimento válida.';
		}
		if (errors['dataMuitoAntiga']) {
			return 'A data de nascimento deve ser igual ou posterior a 1900.';
		}
		if (errors['dataFutura']) {
			return 'A data de nascimento não pode ser futura.';
		}

		return 'Valor inválido.';
	}

	onSubmit(): void {
		
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.hashRequisicao.set(null);
		this.dadosRetornados.set(null);

		if (this.form.invalid) {
			this.form.markAllAsTouched();
			return;
		}

		const raw = this.form.getRawValue();
		const dto: CadastroDTO = {
			nomeRazaoSocial: raw.nomeRazaoSocial.trim(),
			telefone: apenasDigitos(raw.telefone),
			cpfCnpj: apenasDigitos(raw.cpfCnpj),
			dataNascimento: raw.dataNascimento,
			estado: raw.estado
		};

		this.enviando.set(true);

		this.cadastroService.enviarCadastro(dto).subscribe({
			next: (response: CadastroResponseDTO) => {
				this.enviando.set(false);
				const hashGerado = response.dados?.hash ?? response.hash ?? null;
				if (hashGerado) {
					this.hashRequisicao.set(hashGerado);
				}
				if (response.success) {
					this.mensagemSucesso.set(
						response.message || 'Cadastro enviado com sucesso!'
					);
					const dadosComHash: CadastroDTO = {
						...(response.dados ?? dto),
						...(hashGerado ? { hash: hashGerado } : {})
					};
					this.dadosRetornados.set(dadosComHash);
				} else {
					this.mensagemErro.set(
						response.message || 'Não foi possível processar o cadastro.'
					);
				}
			},
			error: (err: HttpErrorResponse | Error) => {
				this.enviando.set(false);
				const hashErro =
					err instanceof HttpErrorResponse
						? (err.error?.dados?.hash ?? err.error?.hash ?? null)
						: null;
				if (hashErro) {
					this.hashRequisicao.set(hashErro);
				}
				if (err instanceof HttpErrorResponse && err.error?.message) {
					this.mensagemErro.set(err.error.message);
				} else {
					this.mensagemErro.set(
						err.message || 'Erro ao enviar os dados para o servidor.'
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
	}

	irParaTesteRotas(): void {
		this.router.navigate(['/teste-rotas'], {
			queryParams: { origem: 'formulario' }
		});
	}
}
