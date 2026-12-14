import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { GraficoLinhaComponent } from './grafico-linha.component';

describe('GraficoLinhaComponent', () => {
	it('deve exibir mensagem de aguardo quando houver menos de 2 amostras', async () => {
		await TestBed.configureTestingModule({
			imports: [GraficoLinhaComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();

		const fixture = TestBed.createComponent(GraficoLinhaComponent);
		fixture.componentRef.setInput('titulo', 'Uso de CPU');
		fixture.componentRef.setInput('rotulos', ['12:00:00']);
		fixture.componentRef.setInput('series', [
			{ nome: 'Sistema', cor: '#0b5fff', valores: [30] }
		]);
		fixture.detectChanges();

		expect(fixture.nativeElement.querySelector('.grafico-aguardando')).not.toBeNull();
		expect(fixture.nativeElement.querySelector('svg')).toBeNull();
	});

	it('deve renderizar o gráfico SVG e legendas com 2 ou mais amostras', async () => {
		await TestBed.configureTestingModule({
			imports: [GraficoLinhaComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();

		const fixture = TestBed.createComponent(GraficoLinhaComponent);
		fixture.componentRef.setInput('titulo', 'Uso de Memória');
		fixture.componentRef.setInput('rotulos', ['12:00:00', '12:00:05', '12:00:10']);
		fixture.componentRef.setInput('series', [
			{ nome: 'Heap', cor: '#059669', valores: [40, 45, 52.3] }
		]);
		fixture.detectChanges();

		expect(fixture.nativeElement.querySelector('svg')).not.toBeNull();
		expect(fixture.nativeElement.querySelectorAll('polyline').length).toBe(1);
		expect(fixture.nativeElement.textContent).toContain('52.3%');
	});
});
