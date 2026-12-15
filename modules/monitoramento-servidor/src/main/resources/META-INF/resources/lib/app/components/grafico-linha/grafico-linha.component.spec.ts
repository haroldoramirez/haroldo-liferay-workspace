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

	it('deve plotar corretamente valores numéricos recebidos como string sem zerar a linha', async () => {
		await TestBed.configureTestingModule({
			imports: [GraficoLinhaComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();

		const fixture = TestBed.createComponent(GraficoLinhaComponent);
		fixture.componentRef.setInput('titulo', 'Tráfego de Requisições do Cluster (req/s)');
		fixture.componentRef.setInput('rotulos', ['12:00:00', '12:00:05', '12:00:10']);
		fixture.componentRef.setInput('autoEscala', true);
		fixture.componentRef.setInput('inteiros', true);
		fixture.componentRef.setInput('unidade', '');
		fixture.componentRef.setInput('series', [
			{
				nome: 'Req/s Total (Cluster)',
				cor: '#0b5fff',
				valores: ['0', '120', '240'] as unknown as number[]
			}
		]);
		fixture.detectChanges();

		const series = fixture.componentInstance.seriesRenderizadas();
		expect(series[0].ultimoValor).toBe(240);
		expect(fixture.componentInstance.maximoEfetivo()).toBeGreaterThanOrEqual(240);
		expect(fixture.nativeElement.textContent).toContain('240');
	});
});
