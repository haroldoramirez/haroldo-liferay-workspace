import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
	ExportarGanhadoresDTO,
	RelatorioSorteioConsultaDTO,
	RelatorioSorteioResponseDTO
} from '../models/relatorio-sorteio.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { RelatorioSorteioService } from './relatorio-sorteio.service';

describe('RelatorioSorteioService', () => {
	let service: RelatorioSorteioService;
	let httpMock: HttpTestingController;

	const mockConfig = {
		consultarRelatorioUrl:
			'http://localhost:8080/web/guest/home?p_p_resource_id=/relatorio/consultar',
		exportarGanhadoresUrl:
			'http://localhost:8080/web/guest/home?p_p_resource_id=/relatorio/exportar-ganhadores',
		portletNamespace: '_relatoriosorteioinstantaneo_'
	};

	beforeEach(() => {
		TestBed.configureTestingModule({
			providers: [
				provideHttpClient(),
				provideHttpClientTesting(),
				{ provide: PORTLET_CONFIG, useValue: mockConfig }
			]
		});

		service = TestBed.inject(RelatorioSorteioService);
		httpMock = TestBed.inject(HttpTestingController);
	});

	afterEach(() => {
		httpMock.verify();
	});

	it('deve enviar o RelatorioSorteioConsultaDTO via POST JSON para o ResourceCommand', () => {
		const dto: RelatorioSorteioConsultaDTO = {
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		};

		const mockResponse: RelatorioSorteioResponseDTO = {
			success: true,
			message: 'Consulta realizada com sucesso!',
			hash: 'a'.repeat(64),
			dados: { ...dto, hash: 'a'.repeat(64) }
		};

		let received: RelatorioSorteioResponseDTO | undefined;
		service.consultarRelatorio(dto).subscribe((res) => (received = res));

		const req = httpMock.expectOne(mockConfig.consultarRelatorioUrl);
		expect(req.request.method).toBe('POST');
		expect(req.request.body).toEqual(dto);
		expect(req.request.headers.get('Content-Type')).toBe('application/json');
		expect(req.request.headers.get('Accept')).toBe('application/json');

		req.flush(mockResponse);
		expect(received).toEqual(mockResponse);
	});

	it('deve solicitar o arquivo XLSX via POST com responseType blob', () => {
		const dto: ExportarGanhadoresDTO = {
			codigoCampanha: '2026001',
			nomeCampanha: 'Campanha Teste',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31',
			quantidadePremiados: 10
		};

		const mockBlob = new Blob(['PK'], {
			type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
		});

		let receivedBlob: Blob | null | undefined;
		service
			.exportarGanhadoresXlsx(dto)
			.subscribe((res) => (receivedBlob = res.body));

		const req = httpMock.expectOne(mockConfig.exportarGanhadoresUrl);
		expect(req.request.method).toBe('POST');
		expect(req.request.responseType).toBe('blob');
		expect(req.request.body).toEqual(dto);

		req.flush(mockBlob, {
			headers: {
				'Content-Disposition':
					'attachment; filename="ganhadores-campanha-2026001.xlsx"'
			}
		});
		expect(receivedBlob).toEqual(mockBlob);
	});

	it('deve retornar erro se as URLs do portlet não estiverem configuradas', () => {
		TestBed.resetTestingModule();
		TestBed.configureTestingModule({
			providers: [
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						consultarRelatorioUrl: '',
						exportarGanhadoresUrl: '',
						portletNamespace: ''
					}
				}
			]
		});

		const unconfiguredService = TestBed.inject(RelatorioSorteioService);
		let consultaError: Error | undefined;
		let exportError: Error | undefined;

		unconfiguredService
			.consultarRelatorio({
				codigoCampanha: '2026001',
				dataInicio: '2026-01-01',
				dataFim: '2026-01-31'
			})
			.subscribe({
				error: (err) => (consultaError = err)
			});

		unconfiguredService
			.exportarGanhadoresXlsx({
				codigoCampanha: '2026001',
				dataInicio: '2026-01-01',
				dataFim: '2026-01-31'
			})
			.subscribe({
				error: (err) => (exportError = err)
			});

		expect(consultaError?.message).toContain('ResourceCommand de consulta');
		expect(exportError?.message).toContain('ResourceCommand de exportação');
	});
});
