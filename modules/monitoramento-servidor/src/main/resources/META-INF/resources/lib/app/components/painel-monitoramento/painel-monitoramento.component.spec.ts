import { provideHttpClient } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { criarClusterMock } from '../../testing/metricas.mock';
import { PainelMonitoramentoComponent } from './painel-monitoramento.component';

describe('PainelMonitoramentoComponent', () => {
	it('deve renderizar KPIs, tráfego de requisições HTTP e faixa saudável', async () => {
		await TestBed.configureTestingModule({
			imports: [PainelMonitoramentoComponent],
			providers: [provideZonelessChangeDetection(), provideHttpClient()]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.aplicarClusterSnapshot(criarClusterMock());

		const fixture = TestBed.createComponent(PainelMonitoramentoComponent);
		fixture.detectChanges();

		const text = fixture.nativeElement.textContent;
		expect(fixture.nativeElement.querySelector('.saude-ok-bar')).not.toBeNull();
		expect(text).toContain('Requisições HTTP Recebidas');
		expect(text).toContain('18.5 req/s');
		expect(text).toContain('4 em andamento agora');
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
		service.aplicarClusterSnapshot(
			criarClusterMock({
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
