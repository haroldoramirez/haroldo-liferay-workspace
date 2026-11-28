import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
	TurnstileApi,
	TurnstileRenderOptions,
	TurnstileScriptLoaderService
} from '../../services/turnstile-script-loader.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { CloudflareTurnstileComponent } from './cloudflare-turnstile.component';

describe('CloudflareTurnstileComponent', () => {
	let capturedOptions: TurnstileRenderOptions | null;
	let mockApi: TurnstileApi;

	beforeEach(async () => {
		capturedOptions = null;
		mockApi = {
			render: vi.fn((_container: HTMLElement, options: TurnstileRenderOptions) => {
				capturedOptions = options;
				return 'widget-1';
			}),
			reset: vi.fn(),
			remove: vi.fn()
		};

		await TestBed.configureTestingModule({
			imports: [CloudflareTurnstileComponent],
			providers: [
				provideZonelessChangeDetection(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						validarDocumentoUrl: '',
						consultarIdentificadorUrl: '',
						portletNamespace: '',
						turnstileSiteKey: '1x00000000000000000000AA'
					}
				},
				{
					provide: TurnstileScriptLoaderService,
					useValue: {
						load: vi.fn(() => Promise.resolve(mockApi))
					}
				}
			]
		}).compileComponents();
	});

	it('deve renderizar o widget Turnstile e emitir token no callback', async () => {
		const fixture = TestBed.createComponent(CloudflareTurnstileComponent);
		const tokensEmitidos: Array<string | null> = [];
		fixture.componentInstance.tokenChange.subscribe((token) =>
			tokensEmitidos.push(token)
		);

		fixture.detectChanges();
		await Promise.resolve();
		fixture.detectChanges();

		expect(mockApi.render).toHaveBeenCalledTimes(1);
		expect(capturedOptions?.sitekey).toBe('1x00000000000000000000AA');

		capturedOptions?.callback?.('cf-token-teste');
		expect(tokensEmitidos).toEqual(['cf-token-teste']);

		capturedOptions?.['expired-callback']?.();
		expect(tokensEmitidos).toEqual(['cf-token-teste', null]);
	});

	it('deve chamar reset e remove no ciclo de vida do componente', async () => {
		const fixture = TestBed.createComponent(CloudflareTurnstileComponent);
		fixture.detectChanges();
		await Promise.resolve();

		fixture.componentInstance.reset();
		expect(mockApi.reset).toHaveBeenCalledWith('widget-1');

		fixture.destroy();
		expect(mockApi.remove).toHaveBeenCalledWith('widget-1');
	});

	it('deve exibir erro quando o script do Turnstile falhar ao carregar', async () => {
		TestBed.resetTestingModule();
		await TestBed.configureTestingModule({
			imports: [CloudflareTurnstileComponent],
			providers: [
				provideZonelessChangeDetection(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						validarDocumentoUrl: '',
						consultarIdentificadorUrl: '',
						portletNamespace: '',
						turnstileSiteKey: '1x00000000000000000000AA'
					}
				},
				{
					provide: TurnstileScriptLoaderService,
					useValue: {
						load: vi.fn(() => Promise.reject(new Error('Falha de rede')))
					}
				}
			]
		}).compileComponents();

		const fixture = TestBed.createComponent(CloudflareTurnstileComponent);
		fixture.detectChanges();
		await Promise.resolve();
		await Promise.resolve();
		fixture.detectChanges();

		expect(fixture.componentInstance.erroCarregamento()).toContain(
			'Não foi possível carregar o CAPTCHA'
		);
	});
});