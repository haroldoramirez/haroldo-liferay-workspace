import { FormControl, FormGroup } from '@angular/forms';
import { describe, expect, it } from 'vitest';
import {
	apenasDigitos,
	codigoCampanhaValidator,
	dataIsoValidator,
	isDataIsoValida,
	periodoValidoValidator
} from './relatorio-sorteio.validators';

describe('relatorio-sorteio.validators', () => {
	it('deve remover caracteres não numéricos com apenasDigitos', () => {
		expect(apenasDigitos('CAMP-2026/001!')).toBe('2026001');
		expect(apenasDigitos('987654')).toBe('987654');
		expect(apenasDigitos('abc')).toBe('');
	});

	it('deve validar datas ISO válidas e rejeitar datas inexistentes', () => {
		expect(isDataIsoValida('2026-01-15')).toBe(true);
		expect(isDataIsoValida('2024-02-29')).toBe(true);
		expect(isDataIsoValida('2026-02-29')).toBe(false);
		expect(isDataIsoValida('15/01/2026')).toBe(false);
	});

	it('deve aceitar apenas números no código da campanha', () => {
		const validator = codigoCampanhaValidator();

		expect(validator(new FormControl('12345'))).toBeNull();
		expect(validator(new FormControl('2026001'))).toBeNull();
		expect(validator(new FormControl(''))).toBeNull();
		expect(validator(new FormControl('1'.repeat(51)))).toEqual({
			codigoLongo: true
		});
		expect(validator(new FormControl('CAMP-2026'))).toEqual({
			codigoInvalido: true
		});
		expect(validator(new FormControl('123abc'))).toEqual({
			codigoInvalido: true
		});
	});

	it('deve validar formato de data ISO no controle', () => {
		const validator = dataIsoValidator();

		expect(validator(new FormControl('2026-12-01'))).toBeNull();
		expect(validator(new FormControl('2026-02-30'))).toEqual({
			dataInvalida: true
		});
	});

	it('deve rejeitar período quando dataFim for anterior a dataInicio', () => {
		const group = new FormGroup(
			{
				dataInicio: new FormControl('2026-06-20'),
				dataFim: new FormControl('2026-06-10')
			},
			{ validators: periodoValidoValidator() }
		);

		expect(group.errors).toEqual({ dataFimAnteriorInicio: true });

		group.patchValue({ dataFim: '2026-06-20' });
		expect(group.errors).toBeNull();

		group.patchValue({ dataFim: '2026-06-25' });
		expect(group.errors).toBeNull();
	});
});
