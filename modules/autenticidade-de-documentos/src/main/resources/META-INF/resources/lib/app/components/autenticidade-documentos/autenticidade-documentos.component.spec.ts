import { provideHttpClient } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TurnstileScriptLoaderService } from '../../services/turnstile-script-loader.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { AutenticidadeDocumentosComponent } from './autenticidade-documentos.component';

describe('AutenticidadeDocumentosComponent', () => {
	beforeEach(async () => {
		await TestBed.configureTestingModule({
			imports: [AutenticidadeDocumentosComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						validarDocumentoUrl: '/validar',
						consultarIdentificadorUrl: '/identificador',
						portletNamespace: '_test_',
						turnstileSiteKey: '1x00000000000000000000AA'
					}
				},
				{
					provide: TurnstileScriptLoaderService,
					useValue: {
						load: vi.fn(() =>
							Promise.resolve({
								render: vi.fn(() => 'widget-tab'),
								reset: vi.fn(),
								remove: vi.fn()
							})
						)
					}
				}
			]
		}).compileComponents();
	});

	it('deve exibir as duas abas com Validação de Documento ativa por padrão', () => {
		const fixture = TestBed.createComponent(AutenticidadeDocumentosComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const tabValidacao = el.querySelector<HTMLButtonElement>('#tab-validacao');
		const tabIdentificador =
			el.querySelector<HTMLButtonElement>('#tab-identificador');

		expect(tabValidacao?.textContent?.trim()).toBe('Validação de Documento');
		expect(tabIdentificador?.textContent?.trim()).toBe(
			'Identificador do Arquivo'
		);
		expect(tabValidacao?.getAttribute('aria-selected')).toBe('true');
		expect(tabIdentificador?.getAttribute('aria-selected')).toBe('false');
		expect(el.querySelector('app-validacao-documento-form')).toBeTruthy();
		expect(el.querySelector('app-identificador-arquivo-form')).toBeNull();
	});

	it('deve alternar para a aba Identificador do Arquivo ao clicar na aba', () => {
		const fixture = TestBed.createComponent(AutenticidadeDocumentosComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const tabIdentificador =
			el.querySelector<HTMLButtonElement>('#tab-identificador');
		tabIdentificador?.click();
		fixture.detectChanges();

		expect(fixture.componentInstance.abaAtiva()).toBe('identificador');
		expect(tabIdentificador?.getAttribute('aria-selected')).toBe('true');
		expect(el.querySelector('app-identificador-arquivo-form')).toBeTruthy();
		expect(el.querySelector('app-validacao-documento-form')).toBeNull();
	});
});