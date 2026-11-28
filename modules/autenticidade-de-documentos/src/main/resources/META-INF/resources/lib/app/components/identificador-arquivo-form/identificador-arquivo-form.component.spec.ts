import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { IdentificadorArquivoResponseDTO } from '../../models/autenticidade.dto';
import { AutenticidadeDocumentoService } from '../../services/autenticidade-documento.service';
import {
	TurnstileApi,
	TurnstileScriptLoaderService
} from '../../services/turnstile-script-loader.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { IdentificadorArquivoFormComponent } from './identificador-arquivo-form.component';

describe('IdentificadorArquivoFormComponent', () => {
	let consultarIdentificadorMock: ReturnType<typeof vi.fn>;
	let mockTurnstileApi: TurnstileApi;

	beforeEach(async () => {
		consultarIdentificadorMock = vi.fn();
		mockTurnstileApi = {
			render: vi.fn(() => 'widget-id'),
			reset: vi.fn(),
			remove: vi.fn()
		};

		await TestBed.configureTestingModule({
			imports: [IdentificadorArquivoFormComponent],
			providers: [
				provideZonelessChangeDetection(),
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
						load: vi.fn(() => Promise.resolve(mockTurnstileApi))
					}
				},
				{
					provide: AutenticidadeDocumentoService,
					useValue: {
						consultarIdentificador: consultarIdentificadorMock
					}
				}
			]
		}).compileComponents();
	});

	it('deve renderizar os campos Código Verificador, Código CRC, widget Turnstile e botões Consultar e Limpar', () => {
		const fixture = TestBed.createComponent(IdentificadorArquivoFormComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const buttons = Array.from(el.querySelectorAll('button')).map((b) =>
			b.textContent?.trim()
		);

		expect(el.querySelector('#codigoVerificador')).toBeTruthy();
		expect(el.querySelector('#codigoCrc')).toBeTruthy();
		expect(el.querySelector('app-cloudflare-turnstile')).toBeTruthy();
		expect(buttons).toEqual(['Consultar', 'Limpar']);
	});

	it('não deve consultar quando campos ou CAPTCHA estiverem inválidos', () => {
		const fixture = TestBed.createComponent(IdentificadorArquivoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		component.onSubmit();
		fixture.detectChanges();

		expect(consultarIdentificadorMock).not.toHaveBeenCalled();
		expect(component.obterErroCampo('codigoVerificador')).toBe(
			'Este campo é obrigatório.'
		);
		expect(component.obterErroCampo('codigoCrc')).toBe(
			'Este campo é obrigatório.'
		);
		expect(component.obterErroCampo('turnstileToken')).toContain('CAPTCHA');
	});

	it('deve enviar DTO normalizado com token CAPTCHA para o ResourceCommand e resetar CAPTCHA após resposta', async () => {
		const response$ = new Subject<IdentificadorArquivoResponseDTO>();
		consultarIdentificadorMock.mockReturnValue(response$.asObservable());

		const fixture = TestBed.createComponent(IdentificadorArquivoFormComponent);
		fixture.detectChanges();
		await Promise.resolve();

		const component = fixture.componentInstance;
		component.form.patchValue({
			codigoVerificador: '  01234567  ',
			codigoCrc: '  8A9B0C1D  '
		});
		component.onTurnstileTokenChange('cf-token-id');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.consultando()).toBe(true);
		expect(
			fixture.nativeElement.querySelector('.fullscreen-loader-overlay')
		).toBeTruthy();
		expect(consultarIdentificadorMock).toHaveBeenCalledWith({
			codigoVerificador: '01234567',
			codigoCrc: '8A9B0C1D',
			turnstileToken: 'cf-token-id'
		});

		response$.next({
			success: true,
			message: 'Identificador consultado com sucesso!',
			dados: {
				codigoVerificador: '01234567',
				codigoCrc: '8A9B0C1D'
			}
		});
		response$.complete();
		fixture.detectChanges();

		expect(component.consultando()).toBe(false);
		expect(component.mensagemSucesso()).toBe(
			'Identificador consultado com sucesso!'
		);
		expect(component.dadosRetornados()).toEqual({
			codigoVerificador: '01234567',
			codigoCrc: '8A9B0C1D'
		});
		expect(component.form.controls.turnstileToken.value).toBe('');
		expect(mockTurnstileApi.reset).toHaveBeenCalledWith('widget-id');
	});

	it('deve exibir erro em falha e resetar campos ao clicar em Limpar', async () => {
		consultarIdentificadorMock.mockReturnValue(
			throwError(() => new Error('Erro de servidor'))
		);

		const fixture = TestBed.createComponent(IdentificadorArquivoFormComponent);
		fixture.detectChanges();
		await Promise.resolve();

		const component = fixture.componentInstance;
		component.form.patchValue({
			codigoVerificador: '01234567',
			codigoCrc: '8A9B0C1D'
		});
		component.onTurnstileTokenChange('cf-token-id');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.mensagemErro()).toBe('Erro de servidor');

		component.limpar();
		fixture.detectChanges();

		expect(component.form.controls.codigoVerificador.value).toBe('');
		expect(component.form.controls.codigoCrc.value).toBe('');
		expect(component.form.controls.turnstileToken.value).toBe('');
		expect(component.mensagemErro()).toBeNull();
	});

	it('deve tratar retorno com success false', () => {
		consultarIdentificadorMock.mockReturnValue(
			of({ success: false, message: 'Documento não encontrado.' })
		);

		const fixture = TestBed.createComponent(IdentificadorArquivoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		component.form.patchValue({
			codigoVerificador: '01234567',
			codigoCrc: '8A9B0C1D'
		});
		component.onTurnstileTokenChange('cf-token-id');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.mensagemErro()).toBe('Documento não encontrado.');
	});
});