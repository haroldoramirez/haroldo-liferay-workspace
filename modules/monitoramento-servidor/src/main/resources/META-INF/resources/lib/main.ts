import { bootstrapApplication } from '@angular/platform-browser';
import { ApplicationRef, provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withHashLocation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { appRoutes } from './app/app.routes';
import { PortletConfig } from './app/models/server-metrics.model';
import { PORTLET_CONFIG } from './app/tokens/portlet-config.token';

let appRef: ApplicationRef | null = null;
let isMounting = false;

async function mountAngularApp(config?: Partial<PortletConfig>) {
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector('app-monitoramento-servidor');
	if (!hostElement) {
		return;
	}

	const autenticadoAttr =
		hostElement.getAttribute('data-usuario-autenticado') === 'true';

	const portletConfig: PortletConfig = {
		obterMetricasUrl:
			config?.obterMetricasUrl ||
			hostElement.getAttribute('data-obter-metricas-url') ||
			'',
		executarGcUrl:
			config?.executarGcUrl ||
			hostElement.getAttribute('data-executar-gc-url') ||
			'',
		pageToken:
			config?.pageToken ||
			hostElement.getAttribute('data-page-token') ||
			'',
		portletNamespace:
			config?.portletNamespace ||
			hostElement.getAttribute('data-portlet-namespace') ||
			'',
		usuario: {
			autenticado: config?.usuario?.autenticado ?? autenticadoAttr,
			nome:
				config?.usuario?.nome ??
				hostElement.getAttribute('data-usuario-nome') ??
				'',
			email:
				config?.usuario?.email ??
				hostElement.getAttribute('data-usuario-email') ??
				''
		}
	};

	isMounting = true;

	try {
		if (appRef) {
			appRef.destroy();
			appRef = null;
		}

		hostElement.innerHTML = '';

		appRef = await bootstrapApplication(AppComponent, {
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideRouter(appRoutes, withHashLocation()),
				{
					provide: PORTLET_CONFIG,
					useValue: portletConfig
				}
			]
		});
	} catch (err) {
		console.error('Erro ao inicializar Angular 21 no Monitoramento do Servidor:', err);
	} finally {
		isMounting = false;
	}
}

(window as any).mountMonitoramentoServidorPortlet = mountAngularApp;
