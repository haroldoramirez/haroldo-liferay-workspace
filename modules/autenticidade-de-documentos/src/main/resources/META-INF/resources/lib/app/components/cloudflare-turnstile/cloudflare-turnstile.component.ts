import {
	AfterViewInit,
	Component,
	ElementRef,
	inject,
	input,
	OnDestroy,
	output,
	signal,
	viewChild
} from '@angular/core';
import {
	TurnstileApi,
	TurnstileScriptLoaderService
} from '../../services/turnstile-script-loader.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';

@Component({
	selector: 'app-cloudflare-turnstile',
	standalone: true,
	templateUrl: './cloudflare-turnstile.component.html',
	styleUrl: './cloudflare-turnstile.component.css'
})
export class CloudflareTurnstileComponent implements AfterViewInit, OnDestroy {
	
	private readonly portletConfig = inject(PORTLET_CONFIG);
	private readonly scriptLoader = inject(TurnstileScriptLoaderService);

	readonly siteKey = input<string | null>(null);
	readonly tokenChange = output<string | null>();
	readonly container = viewChild.required<ElementRef<HTMLDivElement>>('turnstileContainer');
	readonly carregando = signal(false);
	readonly erroCarregamento = signal<string | null>(null);

	private turnstileApi: TurnstileApi | null = null;
	private widgetId: string | null = null;
	private destroyed = false;

	ngAfterViewInit(): void {
		
		const effectiveSiteKey = (
			this.siteKey() ||
			this.portletConfig.turnstileSiteKey ||
			''
		).trim();

		if (!effectiveSiteKey) {
			this.erroCarregamento.set(
				'Chave pública (site key) do Cloudflare Turnstile não configurada.'
			);
			return;
		}

		this.carregando.set(true);
		this.erroCarregamento.set(null);

		this.scriptLoader
			.load()
			.then((api) => {
				if (this.destroyed) {
					return;
				}
				this.turnstileApi = api;
				this.carregando.set(false);
				this.renderWidget(api, effectiveSiteKey);
			})
			.catch(() => {
				if (this.destroyed) {
					return;
				}
				this.carregando.set(false);
				this.erroCarregamento.set(
					'Não foi possível carregar o CAPTCHA Cloudflare Turnstile. Verifique sua conexão e recarregue a página.'
				);
				this.tokenChange.emit(null);
			});
	}

	ngOnDestroy(): void {
		this.destroyed = true;
		if (this.turnstileApi && this.widgetId) {
			try {
				this.turnstileApi.remove(this.widgetId);
			} catch {
				// Ignora falha ao remover widget já descartado pelo DOM.
			}
			this.widgetId = null;
		}
	}

	reset(): void {
		this.erroCarregamento.set(null);
		this.tokenChange.emit(null);
		if (this.turnstileApi && this.widgetId) {
			try {
				this.turnstileApi.reset(this.widgetId);
			} catch {
				// Ignora falha caso o widget ainda não esteja pronto.
			}
		}
	}

	private renderWidget(api: TurnstileApi, sitekey: string): void {
		
		const host = this.container().nativeElement;
		host.innerHTML = '';

		this.widgetId = api.render(host, {
			sitekey,
			theme: 'light',
			language: 'pt-br',
			callback: (token: string) => {
				if (this.destroyed) {
					return;
				}
				this.erroCarregamento.set(null);
				this.tokenChange.emit(token);
			},
			'expired-callback': () => {
				if (this.destroyed) {
					return;
				}
				this.tokenChange.emit(null);
			},
			'error-callback': () => {
				if (this.destroyed) {
					return;
				}
				this.tokenChange.emit(null);
				this.erroCarregamento.set(
					'Falha na verificação de segurança do Cloudflare Turnstile. Tente novamente.'
				);
			}
		});
		
	}
}