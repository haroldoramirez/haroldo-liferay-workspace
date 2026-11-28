import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
	ValidacaoDocumentoDTO,
	ValidacaoDocumentoResponseDTO
} from '../../models/autenticidade.dto';
import { AutenticidadeDocumentoService } from '../../services/autenticidade-documento.service';
import {
	arquivoPdfValidator,
	formatarTamanhoArquivo
} from '../../validators/autenticidade.validators';
import { CloudflareTurnstileComponent } from '../cloudflare-turnstile/cloudflare-turnstile.component';

@Component({
	selector: 'app-validacao-documento-form',
	standalone: true,
	imports: [ReactiveFormsModule, CloudflareTurnstileComponent],
	templateUrl: './validacao-documento-form.component.html',
	styleUrl: './validacao-documento-form.component.css'
})
export class ValidacaoDocumentoFormComponent {
	private readonly fb = inject(FormBuilder);
	private readonly autenticidadeService = inject(AutenticidadeDocumentoService);

	readonly fileInput = viewChild<ElementRef<HTMLInputElement>>('fileInput');
	readonly turnstile = viewChild<CloudflareTurnstileComponent>('turnstile');

	readonly consultando = signal(false);
	readonly arquivoSelecionado = signal<File | null>(null);
	readonly mensagemSucesso = signal<string | null>(null);
	readonly mensagemErro = signal<string | null>(null);
	readonly dadosRetornados = signal<ValidacaoDocumentoDTO | null>(null);

	readonly form = this.fb.group({
		arquivo: this.fb.control<File | null>(null, [
			Validators.required,
			arquivoPdfValidator()
		]),
		turnstileToken: this.fb.nonNullable.control('', [Validators.required])
	});

	onArquivoChange(event: Event): void {
		const input = event.target as HTMLInputElement;
		const file = input.files && input.files.length > 0 ? input.files[0] : null;

		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.dadosRetornados.set(null);

		this.arquivoSelecionado.set(file);
		const control = this.form.controls.arquivo;
		control.setValue(file);
		control.markAsDirty();
		control.markAsTouched();
		control.updateValueAndValidity();
	}

	onTurnstileTokenChange(token: string | null): void {
		const control = this.form.controls.turnstileToken;
		control.setValue(token ?? '');
		control.markAsDirty();
		control.updateValueAndValidity();
	}

	campoInvalido(): boolean {
		const control = this.form.controls.arquivo;
		return control.invalid && (control.dirty || control.touched);
	}

	obterErroArquivo(): string | null {
		const control = this.form.controls.arquivo;
		if (!control.invalid || (!control.dirty && !control.touched)) {
			return null;
		}

		const errors = control.errors;
		if (!errors) {
			return null;
		}

		if (errors['required']) {
			return 'Selecione um documento no formato PDF para consultar.';
		}
		if (errors['formatoInvalido']) {
			return 'Formato inválido. Selecione apenas arquivos no formato PDF (.pdf).';
		}
		if (errors['arquivoVazio']) {
			return 'O arquivo PDF selecionado está vazio.';
		}
		if (errors['tamanhoExcedido']) {
			return 'O arquivo PDF excede o tamanho máximo permitido de 10 MB.';
		}

		return 'Arquivo inválido.';
	}

	obterErroCaptcha(): string | null {
		const control = this.form.controls.turnstileToken;
		if (!control.invalid || (!control.dirty && !control.touched)) {
			return null;
		}

		if (control.errors?.['required']) {
			return 'Confirme a verificação de segurança (CAPTCHA) antes de consultar.';
		}

		return null;
	}

	formatarTamanho(bytes: number): string {
		return formatarTamanhoArquivo(bytes);
	}

	onSubmit(): void {
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.dadosRetornados.set(null);

		if (this.form.invalid) {
			this.form.markAllAsTouched();
			return;
		}

		const arquivo = this.form.controls.arquivo.value;
		const turnstileToken = this.form.controls.turnstileToken.value;
		if (!arquivo || !turnstileToken) {
			this.form.markAllAsTouched();
			return;
		}

		this.consultando.set(true);

		this.autenticidadeService
			.validarDocumento(arquivo, turnstileToken)
			.subscribe({
				next: (response: ValidacaoDocumentoResponseDTO) => {
					this.consultando.set(false);
					this.resetarCaptcha();
					if (response.success) {
						this.mensagemSucesso.set(
							response.message || 'Documento validado com sucesso!'
						);
						this.dadosRetornados.set(response.dados ?? null);
					} else {
						this.mensagemErro.set(
							response.message || 'Não foi possível validar o documento.'
						);
					}
				},
				error: (err: HttpErrorResponse | Error) => {
					this.consultando.set(false);
					this.resetarCaptcha();
					if (err instanceof HttpErrorResponse && err.error?.message) {
						this.mensagemErro.set(err.error.message);
					} else {
						this.mensagemErro.set(
							err.message ||
								'Erro ao consultar a validação do documento no servidor.'
						);
					}
				}
			});
	}

	limpar(): void {
		this.form.reset({ arquivo: null, turnstileToken: '' });
		this.arquivoSelecionado.set(null);
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.dadosRetornados.set(null);
		this.resetarCaptcha();

		const inputEl = this.fileInput()?.nativeElement;
		if (inputEl) {
			inputEl.value = '';
		}
	}

	private resetarCaptcha(): void {
		this.form.controls.turnstileToken.setValue('');
		this.form.controls.turnstileToken.markAsPristine();
		this.form.controls.turnstileToken.markAsUntouched();
		this.turnstile()?.reset();
	}
}