import { describe, expect, it } from 'vitest';
import {
	formatarBytes,
	formatarHorario,
	formatarNumeroCompacto,
	formatarPercentual,
	formatarRps,
	limitarPercentual,
	nivelPorPercentual
} from './formatters.util';

describe('formatters.util', () => {
	it('deve formatar bytes em unidades legíveis', () => {
		expect(formatarBytes(0)).toBe('0 B');
		expect(formatarBytes(512)).toBe('512 B');
		expect(formatarBytes(1024)).toBe('1.00 KB');
		expect(formatarBytes(512 * 1024 * 1024)).toBe('512.0 MB');
		expect(formatarBytes(2 * 1024 * 1024 * 1024)).toBe('2.00 GB');
		expect(formatarBytes(-1)).toBe('Ilimitado');
		expect(formatarBytes(undefined)).toBe('N/D');
	});

	it('deve formatar percentuais corretamente', () => {
		expect(formatarPercentual(45.67)).toBe('45.7%');
		expect(formatarPercentual(-1)).toBe('N/D');
		expect(formatarPercentual(null)).toBe('N/D');
	});

	it('deve classificar nível do indicador de acordo com os limites', () => {
		expect(nivelPorPercentual(40)).toBe('saudavel');
		expect(nivelPorPercentual(75)).toBe('atencao');
		expect(nivelPorPercentual(90)).toBe('critico');
		expect(nivelPorPercentual(-1)).toBe('saudavel');
	});

	it('deve limitar percentuais entre 0 e 100', () => {
		expect(limitarPercentual(-10)).toBe(0);
		expect(limitarPercentual(55.5)).toBe(55.5);
		expect(limitarPercentual(140)).toBe(100);
	});

	it('deve formatar horário ISO ou retornar placeholder', () => {
		expect(formatarHorario('')).toBe('--:--:--');
		expect(formatarHorario('invalido')).toBe('--:--:--');
		expect(formatarHorario('2026-12-14T15:30:45Z')).toMatch(/^\d{2}:\d{2}:\d{2}$/);
	});

	it('deve formatar contadores compactos e taxa de requisições inteira (req/s)', () => {
		expect(formatarNumeroCompacto(450)).toBe('450');
		expect(formatarNumeroCompacto(15400)).toBe('15.4k');
		expect(formatarNumeroCompacto(2500000)).toBe('2.50M');
		expect(formatarRps(0)).toBe('0 req/s');
		expect(formatarRps(0.6)).toBe('1 req/s');
		expect(formatarRps(18.6)).toBe('19 req/s');
		expect(formatarRps(1000)).toBe('1.000 req/s');
		expect(formatarRps(-1)).toBe('0 req/s');
	});
});
