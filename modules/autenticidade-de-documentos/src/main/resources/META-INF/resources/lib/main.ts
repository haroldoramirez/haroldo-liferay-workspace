import { bootstrapApplication } from '@angular/platform-browser';
import { provideZonelessChangeDetection, ApplicationRef } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withHashLocation } from '@angular/router';
import { AppComponent } from './app/app.component';
import { appRoutes } from './app/app.routes';
import { PortletConfig } from './app/models/cadastro.dto';
import { PORTLET_CONFIG } from './app/tokens/portlet-config.token';

let appRef: ApplicationRef | null = null;
let isMounting = false;

async function mountAngularApp(config?: Partial<PortletConfig>) {
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector('app-autenticidade-de-documentos');
	if (!hostElement) {
		return;
	}

	const autenticadoAttr =
		hostElement.getAttribute('data-usuario-autenticado') === 'true';

	const portletConfig: PortletConfig = {
		salvarCadastroUrl:
			config?.salvarCadastroUrl ||
			hostElement.getAttribute('data-salvar-cadastro-url') ||
			'',
		obterEstadosUrl:
			config?.obterEstadosUrl ||
			hostElement.getAttribute('data-obter-estados-url') ||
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

		// Garante que a tag <app-autenticidade-de-documentos> esteja limpa no DOM antes do bootstrap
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
		console.error('Erro ao inicializar Angular 21:', err);
	} finally {
		isMounting = false;
	}
}

// Apenas expõe a função no window (NÃO chame mountAngularApp() aqui no final)
(window as any).mountAutenticidadeDeDocumentosPortlet = mountAngularApp;