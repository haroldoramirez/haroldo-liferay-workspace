import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { afterEach, describe, expect, it } from 'vitest';
import { PortletConfig } from '../models/server-metrics.model';
import { criarMetricasMock } from '../testing/metricas.mock';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { MonitoramentoService } from './monitoramento.service';

describe('MonitoramentoService', () => {
	let httpTesting: HttpTestingController | null = null;

	afterEach(() => {
		httpTesting?.verify();
		httpTesting = null;
	});

	function setup(config: Partial<PortletConfig> = {}) {
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						obterMetricasUrl: '/api/metricas/status',
						executarGcUrl: '/api/metricas/gc',
						portletNamespace: '_monitoramento_',
						usuario: { autenticado: false, nome: '', email: '' },
						...config
					} satisfies PortletConfig
				}
			]
		});

		httpTesting = TestBed.inject(HttpTestingController);
		return TestBed.inject(MonitoramentoService);
	}

	it('deve consultar métricas via GET, atualizar sinais e acumular histórico', () => {
		const service = setup();
		const snapshot = criarMetricasMock();

		let received = false;
		service.carregarMetricas().subscribe((res) => {
			received = res.success;
		});

		const req = httpTesting!.expectOne('/api/metricas/status');
		expect(req.request.method).toBe('GET');
		req.flush({
			success: true,
			message: 'OK',
			metricas: snapshot
		});

		expect(received).toBe(true);
		expect(service.metricas()?.ambiente.hostname).toBe('srv-liferay-01');
		expect(service.historico().length).toBe(1);
		expect(service.erro()).toBeNull();
		expect(service.latenciaMs()).toBeGreaterThanOrEqual(1);
	});

	it('deve solicitar Garbage Collection via POST e atualizar snapshot', () => {
		const service = setup();
		const snapshotPosGc = criarMetricasMock();

		service.executarGarbageCollection().subscribe();

		const req = httpTesting!.expectOne('/api/metricas/gc');
		expect(req.request.method).toBe('POST');
		req.flush({
			success: true,
			message: 'GC concluído.',
			heapAntesBytes: 1500000000,
			heapDepoisBytes: 1073741824,
			memoriaLiberadaBytes: 426258176,
			metricas: snapshotPosGc
		});

		expect(service.ultimoResultadoGc()?.memoriaLiberadaBytes).toBe(426258176);
		expect(service.metricas()?.ambiente.hostname).toBe('srv-liferay-01');
		expect(service.executandoGc()).toBe(false);
	});

	it('deve retornar erro quando URL de métricas não estiver configurada', () => {
		const service = setup({ obterMetricasUrl: '' });
		let errorMessage = '';

		service.carregarMetricas().subscribe({
			error: (err) => {
				errorMessage = err.message;
			}
		});

		expect(errorMessage).toContain('não configurada');
		expect(service.erro()).toContain('não configurada');
	});

	it('deve alternar auto-refresh e atualizar intervalo de coleta', () => {
		const service = setup();

		expect(service.autoRefreshAtivo()).toBe(true);
		service.alternarAutoRefresh();
		expect(service.autoRefreshAtivo()).toBe(false);

		service.definirIntervaloMs(10000);
		expect(service.intervaloMs()).toBe(10000);
	});
});
