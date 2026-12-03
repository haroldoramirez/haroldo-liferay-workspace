import { HttpErrorResponse, HttpHeaders, HttpResponse } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { appRoutes } from '../../app.routes';
import { RelatorioSorteioService } from '../../services/relatorio-sorteio.service';
import { CampanhaDetalhesComponent } from './campanha-detalhes.component';

describe('CampanhaDetalhesComponent', () => {
	let fixture: ComponentFixture<CampanhaDetalhesComponent>;
	let component: CampanhaDetalhesComponent;
	let service: RelatorioSorteioService;
	let router: Router;

	const resultadoMock = {
		filtro: {
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		},
		campanha: {
			codigo: '2026001',
			nome: 'Sorteio Instantâneo Premiado - Edição Ouro #2026001',
			quantidadeMaximaPremios: 200,
			quantidadePremiados: 50
		}
	};

	beforeEach(async () => {
		await TestBed.configureTestingModule({
			imports: [CampanhaDetalhesComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideRouter(appRoutes)
			]
		}).compileComponents();

		service = TestBed.inject(RelatorioSorteioService);
		router = TestBed.inject(Router);
		service.limparResultadoConsulta();

		fixture = TestBed.createComponent(CampanhaDetalhesComponent);
		component = fixture.componentInstance;
	});

	it('deve exibir aviso Bootstrap quando nenhuma campanha foi consultada', () => {
		fixture.detectChanges();

		const el = fixture.nativeElement as HTMLElement;
		const alert = el.querySelector('.alert.alert-warning');
		expect(alert).not.toBeNull();
		expect(alert?.textContent).toContain('Nenhuma campanha consultada');
	});

	it('deve exibir os detalhes da campanha e o botão de exportar ganhadores XLSX em Bootstrap', () => {
		service.definirResultadoConsulta(resultadoMock);
		fixture.detectChanges();

		const el = fixture.nativeElement as HTMLElement;
		expect(el.querySelector('.container-fluid .card')).not.toBeNull();
		expect(el.querySelector('.progress .progress-bar')).not.toBeNull();
		expect(el.querySelector('table.table')).not.toBeNull();
		expect(el.querySelector('button.btn-success')?.textContent).toContain(
			'Exportar Ganhadores (XLSX)'
		);
		expect(el.textContent).toContain('2026001');
		expect(el.textContent).toContain(
			'Sorteio Instantâneo Premiado - Edição Ouro #2026001'
		);
		expect(el.textContent).toContain('200');
		expect(el.textContent).toContain('50');
		expect(el.textContent).toContain('01/01/2026');
		expect(el.textContent).toContain('31/01/2026');
		expect(component.premiosRestantes()).toBe(150);
		expect(component.percentualPremiados()).toBe(25);
	});

	it('deve exportar o arquivo XLSX de ganhadores ao acionar exportarGanhadores()', () => {
		service.definirResultadoConsulta(resultadoMock);

		const mockBlob = new Blob(['PK'], {
			type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
		});
		const exportSpy = vi
			.spyOn(service, 'exportarGanhadoresXlsx')
			.mockReturnValue(
				of(
					new HttpResponse({
						body: mockBlob,
						headers: new HttpHeaders({
							'Content-Disposition':
								'attachment; filename="ganhadores-campanha-2026001.xlsx"'
						})
					})
				)
			);
		const downloadSpy = vi
			.spyOn(component as any, 'baixarArquivo')
			.mockImplementation(() => {});

		fixture.detectChanges();
		component.exportarGanhadores();
		fixture.detectChanges();

		expect(exportSpy).toHaveBeenCalledWith({
			codigoCampanha: '2026001',
			nomeCampanha:
				'Sorteio Instantâneo Premiado - Edição Ouro #2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31',
			quantidadePremiados: 50
		});
		expect(downloadSpy).toHaveBeenCalledWith(
			mockBlob,
			'ganhadores-campanha-2026001.xlsx'
		);
		expect(component.mensagemExportacaoSucesso()).toContain(
			'ganhadores-campanha-2026001.xlsx'
		);
	});

	it('deve exibir alerta de erro caso a exportação XLSX falhe', () => {
		service.definirResultadoConsulta(resultadoMock);
		vi.spyOn(service, 'exportarGanhadoresXlsx').mockReturnValue(
			throwError(() => new Error('Falha ao gerar XLSX'))
		);

		fixture.detectChanges();
		component.exportarGanhadores();
		fixture.detectChanges();

		expect(component.mensagemExportacaoErro()).toBe(
			'Falha ao gerar XLSX'
		);
		expect(
			fixture.nativeElement.querySelector('.alert.alert-danger')
				?.textContent
		).toContain('Falha ao gerar XLSX');
	});

	it('deve exibir mensagem de acesso negado quando a exportação retornar HTTP 401', () => {
		service.definirResultadoConsulta(resultadoMock);
		vi.spyOn(service, 'exportarGanhadoresXlsx').mockReturnValue(
			throwError(
				() =>
					new HttpErrorResponse({
						status: 401,
						statusText: 'Unauthorized'
					})
			)
		);

		fixture.detectChanges();
		component.exportarGanhadores();
		fixture.detectChanges();

		expect(component.mensagemExportacaoErro()).toContain(
			'É necessário estar autenticado'
		);
	});

	it('deve voltar para a tela de consulta ao clicar no botão de retorno', () => {
		const navigateSpy = vi
			.spyOn(router, 'navigate')
			.mockResolvedValue(true);

		fixture.detectChanges();
		component.voltarParaConsulta();

		expect(navigateSpy).toHaveBeenCalledWith(['/']);
	});
});
