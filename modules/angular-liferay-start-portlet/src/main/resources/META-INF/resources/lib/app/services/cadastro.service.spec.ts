import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { CadastroDTO, CadastroResponseDTO, EstadosResponseDTO } from '../models/cadastro.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { CadastroService } from './cadastro.service';

describe('CadastroService', () => {
	let service: CadastroService;
	let httpMock: HttpTestingController;

	const mockConfig = {
		salvarCadastroUrl: 'http://localhost:8080/web/guest/home?p_p_resource_id=/cadastro/salvar',
		obterEstadosUrl: 'http://localhost:8080/web/guest/home?p_p_resource_id=/cadastro/estados',
		portletNamespace: '_angularliferaystartportlet_',
		usuario: {
			autenticado: false,
			nome: '',
			email: ''
		}
	};

	beforeEach(() => {
		TestBed.configureTestingModule({
			providers: [
				provideHttpClient(),
				provideHttpClientTesting(),
				{ provide: PORTLET_CONFIG, useValue: mockConfig }
			]
		});

		service = TestBed.inject(CadastroService);
		httpMock = TestBed.inject(HttpTestingController);
	});

	afterEach(() => {
		httpMock.verify();
	});

	it('deve consultar os estados no ResourceCommand exclusivo com GET e _ts', () => {
		const mockResponse: EstadosResponseDTO = {
			success: true,
			message: 'Estados carregados com sucesso.',
			estados: [
				{ id: 35, sigla: 'SP', nome: 'São Paulo' },
				{ id: 33, sigla: 'RJ', nome: 'Rio de Janeiro' }
			]
		};

		let received: EstadosResponseDTO | undefined;
		service.obterEstados().subscribe((res) => (received = res));

		const req = httpMock.expectOne((request) =>
			request.url.startsWith(mockConfig.obterEstadosUrl)
		);
		expect(req.request.method).toBe('GET');
		expect(req.request.params.has('_ts')).toBe(true);
		expect(req.request.headers.get('Accept')).toBe('application/json');

		req.flush(mockResponse);
		expect(received).toEqual(mockResponse);
	});

	it('deve enviar o CadastroDTO via POST JSON para o ResourceCommand', () => {
		const dto: CadastroDTO = {
			nomeRazaoSocial: 'Maria Silva',
			telefone: '11987654321',
			cpfCnpj: '52998224725',
			dataNascimento: '1992-04-15',
			estado: 'SP'
		};

		const mockResponse: CadastroResponseDTO = {
			success: true,
			message: 'Cadastro recebido com sucesso!',
			dados: dto
		};

		let received: CadastroResponseDTO | undefined;
		service.enviarCadastro(dto).subscribe((res) => (received = res));

		const req = httpMock.expectOne(mockConfig.salvarCadastroUrl);
		expect(req.request.method).toBe('POST');
		expect(req.request.body).toEqual(dto);
		expect(req.request.headers.get('Content-Type')).toBe('application/json');

		req.flush(mockResponse);
		expect(received).toEqual(mockResponse);
	});

	it('deve retornar erro se URLs do portlet não estiverem configuradas', () => {
		TestBed.resetTestingModule();
		TestBed.configureTestingModule({
			providers: [
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						salvarCadastroUrl: '',
						obterEstadosUrl: '',
						portletNamespace: '',
						usuario: {
							autenticado: false,
							nome: '',
							email: ''
						}
					}
				}
			]
		});

		const unconfiguredService = TestBed.inject(CadastroService);
		let estadosError: Error | undefined;
		let salvarError: Error | undefined;

		unconfiguredService.obterEstados().subscribe({
			error: (err) => (estadosError = err)
		});
		unconfiguredService
			.enviarCadastro({
				nomeRazaoSocial: 'Teste',
				telefone: '11987654321',
				cpfCnpj: '52998224725',
				dataNascimento: '1990-01-01',
				estado: 'SP'
			})
			.subscribe({
				error: (err) => (salvarError = err)
			});

		expect(estadosError?.message).toContain('ResourceCommand de estados');
		expect(salvarError?.message).toContain('ResourceCommand');
	});
});
