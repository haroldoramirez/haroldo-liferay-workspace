import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
	IdentificadorArquivoDTO,
	PortletConfig
} from '../models/autenticidade.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { AutenticidadeDocumentoService } from './autenticidade-documento.service';

describe('AutenticidadeDocumentoService', () => {
	const mockConfig: PortletConfig = {
		validarDocumentoUrl: '/o/portlet/documento/validar',
		consultarIdentificadorUrl: '/o/portlet/documento/identificador',
		portletNamespace: '_autenticidadededocumentos_',
		turnstileSiteKey: '1x00000000000000000000AA'
	};

	let service: AutenticidadeDocumentoService;
	let httpMock: HttpTestingController;

	beforeEach(() => {
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{ provide: PORTLET_CONFIG, useValue: mockConfig }
			]
		});

		service = TestBed.inject(AutenticidadeDocumentoService);
		httpMock = TestBed.inject(HttpTestingController);
	});

	afterEach(() => {
		httpMock.verify();
	});

	it('deve enviar arquivo PDF e turnstileToken via FormData para o ResourceCommand de validação', () => {
		const arquivo = new File(['%PDF-1.7 teste'], 'certidao.pdf', {
			type: 'application/pdf'
		});
		let respostaRecebida: unknown;

		service.validarDocumento(arquivo, 'cf-token-pdf').subscribe((res) => {
			respostaRecebida = res;
		});

		const req = httpMock.expectOne(mockConfig.validarDocumentoUrl);
		expect(req.request.method).toBe('POST');
		expect(req.request.headers.get('Accept')).toBe('application/json');
		expect(req.request.body instanceof FormData).toBe(true);
		const formData = req.request.body as FormData;
		expect(formData.get('arquivo')).toBeTruthy();
		expect(formData.get('turnstileToken')).toBe('cf-token-pdf');

		const mockResponse = {
			success: true,
			message: 'Documento PDF validado!',
			dados: {
				nomeArquivo: 'certidao.pdf',
				tipoConteudo: 'application/pdf',
				tamanhoBytes: arquivo.size,
				hashSha256: 'a'.repeat(64)
			}
		};
		req.flush(mockResponse);

		expect(respostaRecebida).toEqual(mockResponse);
	});

	it('deve enviar JSON de Código Verificador, Código CRC e turnstileToken para o ResourceCommand de identificador', () => {
		const payload: IdentificadorArquivoDTO = {
			codigoVerificador: '01234567',
			codigoCrc: '8A9B0C1D',
			turnstileToken: 'cf-token-id'
		};
		let respostaRecebida: unknown;

		service.consultarIdentificador(payload).subscribe((res) => {
			respostaRecebida = res;
		});

		const req = httpMock.expectOne(mockConfig.consultarIdentificadorUrl);
		expect(req.request.method).toBe('POST');
		expect(req.request.headers.get('Content-Type')).toBe('application/json');
		expect(req.request.body).toEqual(payload);

		const mockResponse = {
			success: true,
			message: 'Identificador consultado!',
			dados: {
				codigoVerificador: '01234567',
				codigoCrc: '8A9B0C1D'
			}
		};
		req.flush(mockResponse);

		expect(respostaRecebida).toEqual(mockResponse);
	});

	it('deve retornar erro quando URLs dos ResourceCommands não estiverem configuradas', () => {
		TestBed.resetTestingModule();
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						validarDocumentoUrl: '',
						consultarIdentificadorUrl: '',
						portletNamespace: '',
						turnstileSiteKey: ''
					}
				}
			]
		});

		const svcSemUrl = TestBed.inject(AutenticidadeDocumentoService);
		const arquivo = new File(['%PDF-1.7'], 'doc.pdf', {
			type: 'application/pdf'
		});
		let erroValidacao = '';
		let erroIdentificador = '';

		svcSemUrl.validarDocumento(arquivo, 'cf-token').subscribe({
			error: (err: Error) => {
				erroValidacao = err.message;
			}
		});
		svcSemUrl
			.consultarIdentificador({
				codigoVerificador: '01234567',
				codigoCrc: '8A9B0C1D',
				turnstileToken: 'cf-token'
			})
			.subscribe({
				error: (err: Error) => {
					erroIdentificador = err.message;
				}
			});

		expect(erroValidacao).toContain('não configurada');
		expect(erroIdentificador).toContain('não configurada');
	});
});