import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
	IdentificadorArquivoDTO,
	IdentificadorArquivoResponseDTO
} from '../../models/autenticidade.dto';
import { AutenticidadeDocumentoService } from '../../services/autenticidade-documento.service';
import { codigoIdentificadorValidator } from '../../validators/autenticidade.validators';
import { CloudflareTurnstileComponent } from '../cloudflare-turnstile/cloudflare-turnstile.component';

@Component({
	selector: 'app-identificador-arquivo-form',
	standalone: true,
	imports: [ReactiveFormsModule, CloudflareTurnstileComponent],
	templateUrl: './identificador-arquivo-form.component.html',
	styleUrl: './identificador-arquivo-form.component.css'
})
export class IdentificadorArquivoFormComponent {
	
	private readonly fb = inject(FormBuilder);
	private readonly autenticidadeService = inject(AutenticidadeDocumentoService);

	readonly turnstile = viewChild<CloudflareTurnstileComponent>('turnstile');

	readonly consultando = signal(false);
	readonly mensagemSucesso = signal<string | null>(null);
	readonly mensagemErro = signal<string | null>(null);
	readonly dadosRetornados = signal<IdentificadorArquivoDTO | null>(null);

	readonly form = this.fb.nonNullable.group({
		codigoVerificador: [
			'',
			[Validators.required, codigoIdentificadorValidator()]
		],
		codigoCrc: ['', [Validators.required, codigoIdentificadorValidator()]],
		turnstileToken: ['', [Validators.required]]
	});

	onTurnstileTokenChange(token: string | null): void {
		
		const control = this.form.controls.turnstileToken;
		control.setValue(token ?? '');
		control.markAsDirty();
		control.updateValueAndValidity();
		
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

		if (campo === 'turnstileToken' && errors['required']) {
			return 'Confirme a verificação de segurança (CAPTCHA) antes de consultar.';
		}
		if (errors['required']) {
			return 'Este campo é obrigatório.';
		}
		if (errors['codigoCurto']) {
			return 'Informe pelo menos 3 caracteres.';
		}
		if (errors['codigoLongo']) {
			return 'Informe no máximo 64 caracteres.';
		}
		if (errors['codigoInvalido']) {
			return 'Use apenas letras, números, ponto, hífen ou sublinhado.';
		}

		return 'Valor inválido.';
		
	}

	onSubmit(): void {
		
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.dadosRetornados.set(null);

		if (this.form.invalid) {
			this.form.markAllAsTouched();
			return;
		}

		const raw = this.form.getRawValue();
		
		const dto: IdentificadorArquivoDTO = {
			codigoVerificador: raw.codigoVerificador.trim(),
			codigoCrc: raw.codigoCrc.trim(),
			turnstileToken: raw.turnstileToken.trim()
		};

		this.consultando.set(true);

		this.autenticidadeService.consultarIdentificador(dto).subscribe({
			next: (response: IdentificadorArquivoResponseDTO) => {
				
				this.consultando.set(false);
				this.resetarCaptcha();
				
				if (response.success) {
					
					this.mensagemSucesso.set(
						response.message || 'Identificador consultado com sucesso!'
					);
					
					this.dadosRetornados.set(
						response.dados ?? {
							codigoVerificador: dto.codigoVerificador,
							codigoCrc: dto.codigoCrc
						}
					);
					
				} else {
					this.mensagemErro.set(
						response.message || 'Não foi possível consultar o identificador.'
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
							'Erro ao consultar o identificador do arquivo no servidor.'
					);
				}
			}
		});
	}

	limpar(): void {
		this.form.reset();
		this.mensagemSucesso.set(null);
		this.mensagemErro.set(null);
		this.dadosRetornados.set(null);
		this.resetarCaptcha();
	}

	private resetarCaptcha(): void {
		this.form.controls.turnstileToken.setValue('');
		this.form.controls.turnstileToken.markAsPristine();
		this.form.controls.turnstileToken.markAsUntouched();
		this.turnstile()?.reset();
	}
}