import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { ValidacaoDocumentoResponseDTO } from '../../models/autenticidade.dto';
import { AutenticidadeDocumentoService } from '../../services/autenticidade-documento.service';
import {
	TurnstileApi,
	TurnstileScriptLoaderService
} from '../../services/turnstile-script-loader.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { ValidacaoDocumentoFormComponent } from './validacao-documento-form.component';

describe('ValidacaoDocumentoFormComponent', () => {
	let validarDocumentoMock: ReturnType<typeof vi.fn>;
	let mockTurnstileApi: TurnstileApi;

	beforeEach(async () => {
		validarDocumentoMock = vi.fn();
		mockTurnstileApi = {
			render: vi.fn(() => 'widget-pdf'),
			reset: vi.fn(),
			remove: vi.fn()
		};

		await TestBed.configureTestingModule({
			imports: [ValidacaoDocumentoFormComponent],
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
						validarDocumento: validarDocumentoMock
					}
				}
			]
		}).compileComponents();
	});

	it('deve renderizar input aceitando apenas PDF, widget Turnstile e botões Consultar e Limpar', () => {
		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const fileInput = el.querySelector<HTMLInputElement>('#documentoPdf');
		const buttons = Array.from(el.querySelectorAll('button')).map((b) =>
			b.textContent?.trim()
		);

		expect(fileInput).toBeTruthy();
		expect(fileInput?.type).toBe('file');
		expect(fileInput?.accept).toBe('.pdf,application/pdf');
		expect(el.querySelector('app-cloudflare-turnstile')).toBeTruthy();
		expect(buttons).toEqual(['Consultar', 'Limpar']);
	});

	it('não deve consultar quando arquivo PDF ou CAPTCHA não forem preenchidos', () => {
		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		component.onSubmit();
		fixture.detectChanges();

		expect(validarDocumentoMock).not.toHaveBeenCalled();
		expect(component.obterErroArquivo()).toContain('PDF');
		expect(component.obterErroCaptcha()).toContain('CAPTCHA');
	});

	it('não deve consultar quando PDF for válido mas CAPTCHA não for resolvido', () => {
		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		const pdf = new File(['%PDF-1.7 teste'], 'certidao.pdf', {
			type: 'application/pdf'
		});
		component.onArquivoChange({ target: { files: [pdf] } } as unknown as Event);
		component.onSubmit();
		fixture.detectChanges();

		expect(validarDocumentoMock).not.toHaveBeenCalled();
		expect(component.obterErroCaptcha()).toContain('CAPTCHA');
	});

	it('deve rejeitar arquivo que não seja PDF', () => {
		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		const txt = new File(['texto'], 'nota.txt', { type: 'text/plain' });
		component.onArquivoChange({ target: { files: [txt] } } as unknown as Event);
		component.onTurnstileTokenChange('cf-token-ok');
		component.onSubmit();
		fixture.detectChanges();

		expect(validarDocumentoMock).not.toHaveBeenCalled();
		expect(component.obterErroArquivo()).toContain('Formato inválido');
	});

	it('deve enviar arquivo PDF válido e token CAPTCHA, exibindo resultado e resetando CAPTCHA', async () => {
		const response$ = new Subject<ValidacaoDocumentoResponseDTO>();
		validarDocumentoMock.mockReturnValue(response$.asObservable());

		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();
		await Promise.resolve();

		const component = fixture.componentInstance;
		const pdf = new File(['%PDF-1.7 teste'], 'certidao.pdf', {
			type: 'application/pdf'
		});
		component.onArquivoChange({ target: { files: [pdf] } } as unknown as Event);
		component.onTurnstileTokenChange('cf-token-valido');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.consultando()).toBe(true);
		expect(
			fixture.nativeElement.querySelector('.fullscreen-loader-overlay')
		).toBeTruthy();
		expect(validarDocumentoMock).toHaveBeenCalledWith(pdf, 'cf-token-valido');

		response$.next({
			success: true,
			message: 'Documento PDF recebido e validado!',
			dados: {
				nomeArquivo: 'certidao.pdf',
				tipoConteudo: 'application/pdf',
				tamanhoBytes: pdf.size,
				hashSha256: 'abc123'
			}
		});
		response$.complete();
		fixture.detectChanges();

		expect(component.consultando()).toBe(false);
		expect(component.mensagemSucesso()).toBe(
			'Documento PDF recebido e validado!'
		);
		expect(component.dadosRetornados()?.hashSha256).toBe('abc123');
		expect(component.form.controls.turnstileToken.value).toBe('');
		expect(mockTurnstileApi.reset).toHaveBeenCalledWith('widget-pdf');
	});

	it('deve exibir erro quando a chamada ao serviço falhar e limpar tudo ao clicar em Limpar', async () => {
		validarDocumentoMock.mockReturnValue(
			throwError(() => new Error('Falha de comunicação'))
		);

		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();
		await Promise.resolve();

		const component = fixture.componentInstance;
		const pdf = new File(['%PDF-1.7 teste'], 'certidao.pdf', {
			type: 'application/pdf'
		});
		component.onArquivoChange({ target: { files: [pdf] } } as unknown as Event);
		component.onTurnstileTokenChange('cf-token-valido');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.mensagemErro()).toBe('Falha de comunicação');

		component.limpar();
		fixture.detectChanges();

		expect(component.arquivoSelecionado()).toBeNull();
		expect(component.form.controls.arquivo.value).toBeNull();
		expect(component.form.controls.turnstileToken.value).toBe('');
		expect(component.mensagemErro()).toBeNull();
		expect(component.mensagemSucesso()).toBeNull();
	});

	it('deve tratar retorno com success false', () => {
		validarDocumentoMock.mockReturnValue(
			of({ success: false, message: 'PDF inválido no servidor.' })
		);

		const fixture = TestBed.createComponent(ValidacaoDocumentoFormComponent);
		fixture.detectChanges();

		const component = fixture.componentInstance;
		const pdf = new File(['%PDF-1.7'], 'doc.pdf', { type: 'application/pdf' });
		component.onArquivoChange({ target: { files: [pdf] } } as unknown as Event);
		component.onTurnstileTokenChange('cf-token-valido');
		component.onSubmit();
		fixture.detectChanges();

		expect(component.mensagemErro()).toBe('PDF inválido no servidor.');
	});
});