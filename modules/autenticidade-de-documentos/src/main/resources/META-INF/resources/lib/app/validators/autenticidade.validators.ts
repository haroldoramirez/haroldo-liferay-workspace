import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const MAX_PDF_SIZE_BYTES = 10 * 1024 * 1024;

const ALLOWED_PDF_MIMES = new Set([
	'application/pdf',
	'application/x-pdf'
]);

const CODIGO_REGEX = /^[A-Za-z0-9._-]+$/;

export function validarArquivoPdf(file: File | null | undefined): ValidationErrors | null {
	if (!file) {
		return { required: true };
	}

	const nome = (file.name ?? '').trim().toLowerCase();
	const mime = (file.type ?? '').trim().toLowerCase();

	if (!nome.endsWith('.pdf')) {
		return { formatoInvalido: true };
	}

	if (mime && !ALLOWED_PDF_MIMES.has(mime)) {
		return { formatoInvalido: true };
	}

	if (file.size <= 0) {
		return { arquivoVazio: true };
	}

	if (file.size > MAX_PDF_SIZE_BYTES) {
		return { tamanhoExcedido: true };
	}

	return null;
}

export function arquivoPdfValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const value = control.value as File | null | undefined;
		if (!value) {
			return null;
		}
		return validarArquivoPdf(value);
	};
}

export function codigoIdentificadorValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const valor = (control.value ?? '').toString().trim();
		if (!valor) {
			return null;
		}
		if (valor.length < 3) {
			return { codigoCurto: true };
		}
		if (valor.length > 64) {
			return { codigoLongo: true };
		}
		if (!CODIGO_REGEX.test(valor)) {
			return { codigoInvalido: true };
		}
		return null;
	};
}

export function formatarTamanhoArquivo(bytes: number): string {
	if (!Number.isFinite(bytes) || bytes < 0) {
		return '0 B';
	}
	if (bytes < 1024) {
		return `${bytes} B`;
	}
	if (bytes < 1024 * 1024) {
		return `${(bytes / 1024).toFixed(1)} KB`;
	}
	return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}