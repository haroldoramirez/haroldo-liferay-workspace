import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';
import { AppComponent } from './app.component';
import { appRoutes } from './app.routes';
import { criarMetricasMock } from './testing/metricas.mock';
import { PORTLET_CONFIG } from './tokens/portlet-config.token';

describe('AppComponent', () => {
	it('deve carregar métricas ao inicializar e exibir status saudável e controles de tempo real', async () => {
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

		const req = httpTesting.expectOne('/api/metricas/status');
		req.flush({
			success: true,
			message: 'OK',
			metricas: criarMetricasMock()
		});

		fixture.detectChanges();

		const text = fixture.nativeElement.textContent;
		expect(text).toContain('Monitoramento do Servidor Liferay');
		expect(text).toContain('Saudável');
		expect(text).toContain('srv-liferay-01');
		expect(text).toContain('Tempo real ativo');

		fixture.componentInstance.alternarAutoRefresh();
		fixture.detectChanges();
		expect(fixture.nativeElement.textContent).toContain('Tempo real pausado');

		fixture.destroy();
		httpTesting.verify();
	});
});
