import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { criarClusterMock, criarMetricasMock } from '../../testing/metricas.mock';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { DetalhesJvmComponent } from './detalhes-jvm.component';

describe('DetalhesJvmComponent', () => {
	it('deve exibir detalhes do ambiente, pools de memória, threads e GC', async () => {
		await TestBed.configureTestingModule({
			imports: [DetalhesJvmComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						obterMetricasUrl: '/api/status',
						executarGcUrl: '/api/gc',
						pageToken: 'tok-detalhes',
						portletNamespace: '_mon_',
						usuario: { autenticado: true, nome: 'Admin', email: 'a@ex.com' }
					}
				}
			]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.aplicarClusterSnapshot(criarClusterMock());

		const fixture = TestBed.createComponent(DetalhesJvmComponent);
		fixture.detectChanges();

		const text = fixture.nativeElement.textContent;
		expect(text).toContain('srv-liferay-01');
		expect(text).toContain('Apache Tomcat/9.0.90');
		expect(text).toContain('G1 Young Generation');
		expect(text).toContain('Metaspace');
		expect(text).toContain('RUNNABLE');
	});

	it('deve acionar Garbage Collection no nó selecionado ao clicar no botão Solicitar GC', async () => {
		await TestBed.configureTestingModule({
			imports: [DetalhesJvmComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						obterMetricasUrl: '/api/status',
						executarGcUrl: '/api/gc',
						pageToken: 'tok-detalhes',
						portletNamespace: '_mon_',
						usuario: { autenticado: true, nome: 'Admin', email: 'a@ex.com' }
					}
				}
			]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		const httpTesting = TestBed.inject(HttpTestingController);
		service.aplicarClusterSnapshot(criarClusterMock());

		const fixture = TestBed.createComponent(DetalhesJvmComponent);
		fixture.detectChanges();

		const btnGc: HTMLButtonElement | null =
			fixture.nativeElement.querySelector('.btn-gc');
		expect(btnGc).not.toBeNull();
		btnGc!.click();

		const req = httpTesting.expectOne('/api/gc');
		expect(req.request.method).toBe('POST');
		expect(req.request.body).toEqual({ nodeId: 'no-01' });
		req.flush({
			success: true,
			nodeId: 'no-01',
			nodeNome: 'Nó 01',
			message: 'Solicitação de Garbage Collection concluída.',
			heapAntesBytes: 1200000000,
			heapDepoisBytes: 900000000,
			memoriaLiberadaBytes: 300000000,
			cluster: criarClusterMock(),
			metricas: criarMetricasMock()
		});

		fixture.detectChanges();
		expect(fixture.nativeElement.querySelector('.gc-feedback')?.textContent).toContain(
			'Solicitação de Garbage Collection concluída.'
		);
		httpTesting.verify();
	});
});
