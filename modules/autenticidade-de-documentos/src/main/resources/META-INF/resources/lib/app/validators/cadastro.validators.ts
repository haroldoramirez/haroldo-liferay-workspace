import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export function apenasDigitos(valor: string | null | undefined): string {
	return (valor ?? '').replace(/\D/g, '');
}

export function formatarTelefone(valor: string): string {
	const digitos = apenasDigitos(valor).slice(0, 11);

	if (digitos.length <= 2) {
		return digitos.length ? `(${digitos}` : '';
	}
	if (digitos.length <= 6) {
		return `(${digitos.slice(0, 2)}) ${digitos.slice(2)}`;
	}
	if (digitos.length <= 10) {
		return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 6)}-${digitos.slice(6)}`;
	}
	return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 7)}-${digitos.slice(7, 11)}`;
}

export function formatarCpfCnpj(valor: string): string {
	const digitos = apenasDigitos(valor).slice(0, 14);

	if (digitos.length <= 11) {
		if (digitos.length <= 3) {
			return digitos;
		}
		if (digitos.length <= 6) {
			return `${digitos.slice(0, 3)}.${digitos.slice(3)}`;
		}
		if (digitos.length <= 9) {
			return `${digitos.slice(0, 3)}.${digitos.slice(3, 6)}.${digitos.slice(6)}`;
		}
		return `${digitos.slice(0, 3)}.${digitos.slice(3, 6)}.${digitos.slice(6, 9)}-${digitos.slice(9, 11)}`;
	}

	if (digitos.length <= 12) {
		return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8)}`;
	}
	return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8, 12)}-${digitos.slice(12, 14)}`;
}

export function validarCpf(cpfLimpo: string): boolean {
	if (cpfLimpo.length !== 11 || /^(\d)\1{10}$/.test(cpfLimpo)) {
		return false;
	}

	let soma = 0;
	for (let i = 0; i < 9; i++) {
		soma += Number(cpfLimpo.charAt(i)) * (10 - i);
	}
	let resto = (soma * 10) % 11;
	if (resto === 10) {
		resto = 0;
	}
	if (resto !== Number(cpfLimpo.charAt(9))) {
		return false;
	}

	soma = 0;
	for (let i = 0; i < 10; i++) {
		soma += Number(cpfLimpo.charAt(i)) * (11 - i);
	}
	resto = (soma * 10) % 11;
	if (resto === 10) {
		resto = 0;
	}
	return resto === Number(cpfLimpo.charAt(10));
}

export function validarCnpj(cnpjLimpo: string): boolean {
	if (cnpjLimpo.length !== 14 || /^(\d)\1{13}$/.test(cnpjLimpo)) {
		return false;
	}

	const pesos1 = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];
	const pesos2 = [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];

	let soma = 0;
	for (let i = 0; i < 12; i++) {
		soma += Number(cnpjLimpo.charAt(i)) * pesos1[i];
	}
	let resto = soma % 11;
	const dv1 = resto < 2 ? 0 : 11 - resto;
	if (dv1 !== Number(cnpjLimpo.charAt(12))) {
		return false;
	}

	soma = 0;
	for (let i = 0; i < 13; i++) {
		soma += Number(cnpjLimpo.charAt(i)) * pesos2[i];
	}
	resto = soma % 11;
	const dv2 = resto < 2 ? 0 : 11 - resto;
	return dv2 === Number(cnpjLimpo.charAt(13));
}

export function nomeRazaoSocialValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const valor = (control.value ?? '').toString().trim();
		if (!valor) {
			return null;
		}
		if (valor.length < 3) {
			return { nomeCurto: true };
		}
		if (valor.length > 150) {
			return { nomeLongo: true };
		}
		return null;
	};
}

export function telefoneValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const digitos = apenasDigitos(control.value);
		if (!digitos) {
			return null;
		}
		if (digitos.length !== 10 && digitos.length !== 11) {
			return { telefoneInvalido: true };
		}
		if (/^(\d)\1+$/.test(digitos)) {
			return { telefoneInvalido: true };
		}
		const ddd = Number(digitos.slice(0, 2));
		if (ddd < 11 || ddd > 99) {
			return { telefoneInvalido: true };
		}
		if (digitos.length === 11 && digitos.charAt(2) !== '9') {
			return { telefoneInvalido: true };
		}
		return null;
	};
}

export function cpfCnpjValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const digitos = apenasDigitos(control.value);
		if (!digitos) {
			return null;
		}
		if (digitos.length === 11) {
			return validarCpf(digitos) ? null : { cpfInvalido: true };
		}
		if (digitos.length === 14) {
			return validarCnpj(digitos) ? null : { cnpjInvalido: true };
		}
		return { cpfCnpjIncompleto: true };
	};
}

export function dataNascimentoValidator(): ValidatorFn {
	return (control: AbstractControl): ValidationErrors | null => {
		const valor = (control.value ?? '').toString().trim();
		if (!valor) {
			return null;
		}

		const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(valor);
		if (!match) {
			return { dataInvalida: true };
		}

		const ano = Number(match[1]);
		const mes = Number(match[2]);
		const dia = Number(match[3]);

		const data = new Date(ano, mes - 1, dia);
		if (
			data.getFullYear() !== ano ||
			data.getMonth() !== mes - 1 ||
			data.getDate() !== dia
		) {
			return { dataInvalida: true };
		}

		if (ano < 1900) {
			return { dataMuitoAntiga: true };
		}

		const hoje = new Date();
		hoje.setHours(0, 0, 0, 0);
		if (data > hoje) {
			return { dataFutura: true };
		}

		return null;
	};
}
