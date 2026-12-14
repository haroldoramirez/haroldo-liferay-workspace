import { provideHttpClient } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { criarMetricasMock } from '../../testing/metricas.mock';
import { PainelMonitoramentoComponent } from './painel-monitoramento.component';

describe('PainelMonitoramentoComponent', () => {
	it('deve renderizar KPIs e faixa saudável quando não houver alertas', async () => {
		await TestBed.configureTestingModule({
			imports: [PainelMonitoramentoComponent],
			providers: [provideZonelessChangeDetection(), provideHttpClient()]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.metricas.set(criarMetricasMock());

		const fixture = TestBed.createComponent(PainelMonitoramentoComponent);
		fixture.detectChanges();

		const text = fixture.nativeElement.textContent;
		expect(fixture.nativeElement.querySelector('.saude-ok-bar')).not.toBeNull();
		expect(text).toContain('32.5%');
		expect(text).toContain('8 núcleos');
		expect(text).toContain('01h 01m 01s');
		expect(text).toContain('1 volume(s)');
	});

	it('deve exibir caixa de alertas quando houver alertas críticos', async () => {
		await TestBed.configureTestingModule({
			imports: [PainelMonitoramentoComponent],
			providers: [provideZonelessChangeDetection(), provideHttpClient()]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.metricas.set(
			criarMetricasMock({
				statusGeral: 'CRITICO',
				alertas: [
					{
						nivel: 'CRITICO',
						categoria: 'Memória Heap',
						mensagem: 'Uso de memória Heap crítico (94.0%).'
					}
				]
			})
		);

		const fixture = TestBed.createComponent(PainelMonitoramentoComponent);
		fixture.detectChanges();

		const alertasBox = fixture.nativeElement.querySelector('.alertas-box');
		expect(alertasBox).not.toBeNull();
		expect(alertasBox.textContent).toContain('Uso de memória Heap crítico (94.0%).');
	});
});
