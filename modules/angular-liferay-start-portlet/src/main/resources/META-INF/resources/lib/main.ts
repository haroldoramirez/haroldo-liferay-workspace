import { bootstrapApplication } from '@angular/platform-browser';
import { provideZonelessChangeDetection, ApplicationRef } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { AppComponent } from './app/app.component';

let appRef: ApplicationRef | null = null;
let isMounting = false;

async function mountAngularApp() {
	if (isMounting) {
		return;
	}

	const hostElement = document.querySelector('app-start-portlet');
	if (!hostElement) {
		return;
	}

	isMounting = true;

	try {
		if (appRef) {
			appRef.destroy();
			appRef = null;
		}

		// Garante que a tag <app-start-portlet> esteja limpa no DOM antes do bootstrap
		hostElement.innerHTML = '';

		appRef = await bootstrapApplication(AppComponent, {
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient()
			]
		});
	} catch (err) {
		console.error('Erro ao inicializar Angular 21:', err);
	} finally {
		isMounting = false;
	}
}

// Apenas expõe a função no window (NÃO chame mountAngularApp() aqui no final)
(window as any).mountStartPortlet = mountAngularApp;