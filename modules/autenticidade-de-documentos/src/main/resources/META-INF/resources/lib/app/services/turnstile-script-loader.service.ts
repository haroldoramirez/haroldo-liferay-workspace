import { Injectable } from '@angular/core';

export interface TurnstileRenderOptions {
	sitekey: string;
	theme?: 'light' | 'dark' | 'auto';
	language?: string;
	callback?: (token: string) => void;
	'expired-callback'?: () => void;
	'error-callback'?: () => void;
}

export interface TurnstileApi {
	render(container: HTMLElement, options: TurnstileRenderOptions): string;
	reset(widgetId?: string): void;
	remove(widgetId?: string): void;
}

declare global {
	interface Window {
		turnstile?: TurnstileApi;
	}
}

const TURNSTILE_SCRIPT_URL = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit';

@Injectable({
	providedIn: 'root'
})
export class TurnstileScriptLoaderService {
	
	private loadingPromise: Promise<TurnstileApi> | null = null;

	load(): Promise<TurnstileApi> {
		
		if (typeof window !== 'undefined' && window.turnstile) {
			return Promise.resolve(window.turnstile);
		}

		if (this.loadingPromise) {
			return this.loadingPromise;
		}

		this.loadingPromise = new Promise<TurnstileApi>((resolve, reject) => {
			
			if (typeof document === 'undefined') {
				
				this.loadingPromise = null;
				reject(new Error('Ambiente sem DOM disponível para carregar o CAPTCHA.'));
				return;
				
			}

			const existingScript = document.querySelector<HTMLScriptElement>(
				'script[data-cf-turnstile-script="true"]'
			);

			const onReady = () => {
				
				if (window.turnstile) {
					resolve(window.turnstile);
				} else {
					this.loadingPromise = null;
					reject(
						new Error('API do Cloudflare Turnstile não ficou disponível.')
					);
				}
				
			};

			const onError = () => {
				
				this.loadingPromise = null;
				reject(
					new Error('Falha ao carregar o script do Cloudflare Turnstile.')
				);
				
			};

			if (existingScript) {
				
				existingScript.addEventListener('load', onReady, { once: true });
				existingScript.addEventListener('error', onError, { once: true });
				return;
				
			}

			const script = document.createElement('script');
			
			script.src = TURNSTILE_SCRIPT_URL;
			script.async = true;
			script.defer = true;
			script.setAttribute('data-cf-turnstile-script', 'true');
			script.addEventListener('load', onReady, { once: true });
			script.addEventListener('error', onError, { once: true });

			document.head.appendChild(script);
			
		});

		return this.loadingPromise;
	}
}