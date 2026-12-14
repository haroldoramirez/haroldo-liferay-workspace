import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AppComponent } from './app.component';
import { appRoutes } from './app.routes';
import { criarClusterMock } from './testing/metricas.mock';
import { PORTLET_CONFIG } from './tokens/portlet-config.token';

describe('AppComponent', () => {
	afterEach(() => {
		vi.useRealTimers();
	});

	it('deve carregar métricas em sequência automática e se recuperar após erro transitório', async () => {
		vi.useFakeTimers();

		await TestBed.configureTestingModule({
			imports: [AppComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				provideRouter(appRoutes),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						obterMetricasUrl: '/api/metricas/status',
						executarGcUrl: '/api/metricas/gc',
						portletNamespace: '_mon_',
						usuario: { autenticado: false, nome: '', email: '' }
					}
				}
			]
		}).compileComponents();

		const httpTesting = TestBed.inject(HttpTestingController);
		const fixture = TestBed.createComponent(AppComponent);
		fixture.detectChanges();

		// Coleta #1
		const req1 = httpTesting.expectOne((r) =>
			r.url.startsWith('/api/metricas/status?_ts=')
		);
		req1.flush({
			success: true,
			message: 'OK',
			cluster: criarClusterMock()
		});
		fixture.detectChanges();

		expect(fixture.nativeElement.textContent).toContain('Monitoramento do Servidor Liferay');
		expect(fixture.nativeElement.textContent).toContain('Saudável');
		expect(fixture.nativeElement.textContent).toContain('1/1 nó(s) online');
		expect(fixture.nativeElement.textContent).toContain('18.5 req/s');
		expect(fixture.nativeElement.textContent).toContain('(#1)');

		// Avança 5s -> Coleta #2 (simula erro transitório sob carga)
		vi.advanceTimersByTime(5000);
		const req2 = httpTesting.expectOne((r) =>
			r.url.startsWith('/api/metricas/status?_ts=')
		);
		req2.flush(
			{ success: false, message: 'Servidor ocupado' },
			{ status: 503, statusText: 'Service Unavailable' }
		);
		fixture.detectChanges();
		expect(fixture.nativeElement.textContent).toContain('Servidor ocupado');

		// Avança mais 5s -> Coleta #3 deve disparar automaticamente e recuperar
		vi.advanceTimersByTime(5000);
		const req3 = httpTesting.expectOne((r) =>
			r.url.startsWith('/api/metricas/status?_ts=')
		);
		req3.flush({
			success: true,
			message: 'OK',
			cluster: criarClusterMock({
				requisicoes: {
					totalRequisicoes: 13500,
					requisicoesPorSegundo: 65.0,
					requisicoesUltimoMinuto: 2100,
					emAndamento: 12,
					picoRequisicoesPorSegundo: 65.0,
					totalErros: 3,
					tempoMedioRespostaMs: 41.2,
					bytesEnviados: 60000000,
					bytesRecebidos: 5000000,
					fonte: 'Tomcat JMX + Filtro HTTP'
				}
			})
		});
		fixture.detectChanges();

		expect(fixture.nativeElement.textContent).toContain('65.0 req/s');
		expect(fixture.nativeElement.textContent).toContain('(#2)');

		fixture.componentInstance.alternarAutoRefresh();
		fixture.detectChanges();
		expect(fixture.nativeElement.textContent).toContain('Tempo real pausado');

		fixture.destroy();
		httpTesting.verify();
	});
});
