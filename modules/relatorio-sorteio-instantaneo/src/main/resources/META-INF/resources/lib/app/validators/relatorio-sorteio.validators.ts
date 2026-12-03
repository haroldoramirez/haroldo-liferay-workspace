import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

const CODIGO_CAMPANHA_MAX_LENGTH = 50;
const CODIGO_CAMPANHA_REGEX = /^\d+$/;
const DATA_ISO_REGEX = /^\d{4}-\d{2}-\d{2}$/;

export function apenasDigitos(valor: string): string {
	return (valor ?? '').replace(/\D/g, '');
}

export function isDataIsoValida(valor: string): boolean {
	if (!DATA_ISO_REGEX.test(valor)) {
		return false;
	}

	const [anoStr, mesStr, diaStr] = valor.split('-');
	const ano = Number(anoStr);
	const mes = Number(mesStr);
	const dia = Number(diaStr);

	const data = new Date(ano, mes - 1, dia);

	return (
		data.getFullYear() === ano &&
		data.getMonth() === mes - 1 &&
		data.getDate() === dia
	);
}

export function codigoCampanhaValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const raw = String(control.value ?? '').trim();
		if (!raw) {
			return null;
		}
		if (raw.length > CODIGO_CAMPANHA_MAX_LENGTH) {
			return { codigoLongo: true };
		}
		if (!CODIGO_CAMPANHA_REGEX.test(raw)) {
			return { codigoInvalido: true };
		}
		return null;
	};
}

export function dataIsoValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const raw = String(control.value ?? '').trim();
		if (!raw) {
			return null;
		}
		if (!isDataIsoValida(raw)) {
			return { dataInvalida: true };
		}
		return null;
	};
}

export function periodoValidoValidator(): ValidatorFn {
	return (group: AbstractControl): ValidationErrors | null => {
		const dataInicio = String(group.get('dataInicio')?.value ?? '').trim();
		const dataFim = String(group.get('dataFim')?.value ?? '').trim();

		if (!dataInicio || !dataFim) {
			return null;
		}

		if (!isDataIsoValida(dataInicio) || !isDataIsoValida(dataFim)) {
			return null;
		}

		if (dataFim < dataInicio) {
			return { dataFimAnteriorInicio: true };
		}

		return null;
	};
}
