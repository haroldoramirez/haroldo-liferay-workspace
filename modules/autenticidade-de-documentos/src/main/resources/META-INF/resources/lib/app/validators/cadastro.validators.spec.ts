import { FormControl } from '@angular/forms';
import { describe, expect, it } from 'vitest';
import {
	apenasDigitos,
	cpfCnpjValidator,
	dataNascimentoValidator,
	formatarCpfCnpj,
	formatarTelefone,
	nomeRazaoSocialValidator,
	telefoneValidator,
	validarCnpj,
	validarCpf
} from './cadastro.validators';

describe('cadastro.validators', () => {
	describe('máscaras e normalização', () => {
		it('deve remover caracteres não numéricos', () => {
			expect(apenasDigitos('(11) 98765-4321')).toBe('11987654321');
			expect(apenasDigitos(null)).toBe('');
		});

		it('deve formatar telefone fixo e celular', () => {
			expect(formatarTelefone('1133445566')).toBe('(11) 3344-5566');
			expect(formatarTelefone('11987654321')).toBe('(11) 98765-4321');
		});

		it('deve formatar CPF e CNPJ', () => {
			expect(formatarCpfCnpj('52998224725')).toBe('529.982.247-25');
			expect(formatarCpfCnpj('11222333000181')).toBe('11.222.333/0001-81');
		});
	});

	describe('validarCpf e validarCnpj', () => {
		it('deve validar CPF correto e rejeitar inválidos', () => {
			expect(validarCpf('52998224725')).toBe(true);
			expect(validarCpf('52998224720')).toBe(false);
			expect(validarCpf('11111111111')).toBe(false);
		});

		it('deve validar CNPJ correto e rejeitar inválidos', () => {
			expect(validarCnpj('11222333000181')).toBe(true);
			expect(validarCnpj('11222333000180')).toBe(false);
			expect(validarCnpj('00000000000000')).toBe(false);
		});
	});

	describe('ValidatorFn do formulário', () => {
		it('nomeRazaoSocialValidator deve validar tamanho mínimo e máximo', () => {
			const validator = nomeRazaoSocialValidator();
			expect(validator(new FormControl('Maria Silva'))).toBeNull();
			expect(validator(new FormControl('AB'))).toEqual({ nomeCurto: true });
			expect(validator(new FormControl('A'.repeat(151)))).toEqual({
				nomeLongo: true
			});
		});

		it('telefoneValidator deve validar fixo/celular e rejeitar inválidos', () => {
			const validator = telefoneValidator();
			expect(validator(new FormControl('(11) 3344-5566'))).toBeNull();
			expect(validator(new FormControl('(11) 98765-4321'))).toBeNull();
			expect(validator(new FormControl('(11) 88765-4321'))).toEqual({
				telefoneInvalido: true
			});
			expect(validator(new FormControl('(05) 98765-4321'))).toEqual({
				telefoneInvalido: true
			});
			expect(validator(new FormControl('11111111111'))).toEqual({
				telefoneInvalido: true
			});
		});

		it('cpfCnpjValidator deve aceitar CPF/CNPJ válidos e sinalizar erros específicos', () => {
			const validator = cpfCnpjValidator();
			expect(validator(new FormControl('529.982.247-25'))).toBeNull();
			expect(validator(new FormControl('11.222.333/0001-81'))).toBeNull();
			expect(validator(new FormControl('529.982.247-20'))).toEqual({
				cpfInvalido: true
			});
			expect(validator(new FormControl('11.222.333/0001-80'))).toEqual({
				cnpjInvalido: true
			});
			expect(validator(new FormControl('12345'))).toEqual({
				cpfCnpjIncompleto: true
			});
		});

		it('dataNascimentoValidator deve rejeitar data futura, muito antiga ou inválida', () => {
			const validator = dataNascimentoValidator();
			expect(validator(new FormControl('1995-05-10'))).toBeNull();
			expect(validator(new FormControl('1899-12-31'))).toEqual({
				dataMuitoAntiga: true
			});
			expect(validator(new FormControl('2099-01-01'))).toEqual({
				dataFutura: true
			});
			expect(validator(new FormControl('2024-02-31'))).toEqual({
				dataInvalida: true
			});
		});
	});
});
