import { HttpErrorResponse } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Subject, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { appRoutes } from '../../app.routes';
import { RelatorioSorteioResponseDTO } from '../../models/relatorio-sorteio.dto';
import { RelatorioSorteioService } from '../../services/relatorio-sorteio.service';
import { RelatorioConsultaComponent } from './relatorio-consulta.component';

describe('RelatorioConsultaComponent', () => {
	let fixture: ComponentFixture<RelatorioConsultaComponent>;
	let component: RelatorioConsultaComponent;
	let router: Router;
	let relatorioServiceMock: {
		consultarRelatorio: ReturnType<typeof vi.fn>;
		definirResultadoConsulta: ReturnType<typeof vi.fn>;
	};

	beforeEach(async () => {
		relatorioServiceMock = {
			consultarRelatorio: vi.fn(),
			definirResultadoConsulta: vi.fn()
		};

		await TestBed.configureTestingModule({
			imports: [RelatorioConsultaComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideRouter(appRoutes),
				{
					provide: RelatorioSorteioService,
					useValue: relatorioServiceMock
				}
			]
		}).compileComponents();

		router = TestBed.inject(Router);
		fixture = TestBed.createComponent(RelatorioConsultaComponent);
		component = fixture.componentInstance;
	});

	it('deve renderizar os 3 campos na mesma linha Bootstrap dentro de container-fluid', () => {
		fixture.detectChanges();

		const el = fixture.nativeElement as HTMLElement;
		const container = el.querySelector('.container-fluid');
		expect(container).not.toBeNull();

		const row = container?.querySelector('form .row');
		expect(row).not.toBeNull();
		expect(row?.querySelector('input#codigoCampanha')).not.toBeNull();
		expect(row?.querySelector('input#dataInicio')).not.toBeNull();
		expect(row?.querySelector('input#dataFim')).not.toBeNull();
	});

	it('deve filtrar caracteres não numéricos no campo Código da Campanha ao digitar', () => {
		fixture.detectChanges();

		const input = fixture.nativeElement.querySelector(
			'input#codigoCampanha'
		) as HTMLInputElement;
		input.value = 'CAMP-2026#09';
		input.dispatchEvent(new Event('input'));
		fixture.detectChanges();

		expect(input.value).toBe('202609');
		expect(component.form.controls.codigoCampanha.value).toBe('202609');
	});

	it('deve preencher Data de Início e Data do Fim com a data atual ao carregar', () => {
		fixture.detectChanges();

		const agora = new Date();
		const hojeEsperado = `${agora.getFullYear()}-${String(agora.getMonth() + 1).padStart(2, '0')}-${String(agora.getDate()).padStart(2, '0')}`;

		expect(component.form.controls.dataInicio.value).toBe(hojeEsperado);
		expect(component.form.controls.dataFim.value).toBe(hojeEsperado);

		const inputInicio = fixture.nativeElement.querySelector(
			'input#dataInicio'
		) as HTMLInputElement;
		const inputFim = fixture.nativeElement.querySelector(
			'input#dataFim'
		) as HTMLInputElement;
		expect(inputInicio.value).toBe(hojeEsperado);
		expect(inputFim.value).toBe(hojeEsperado);
	});

	it('não deve consultar quando houver campos obrigatórios vazios', () => {
		fixture.detectChanges();

		component.form.setValue({
			codigoCampanha: '',
			dataInicio: '',
			dataFim: ''
		});

		component.onSubmit();

		expect(relatorioServiceMock.consultarRelatorio).not.toHaveBeenCalled();
		expect(component.form.invalid).toBe(true);
		expect(component.campoInvalido('codigoCampanha')).toBe(true);
		expect(component.campoInvalido('dataInicio')).toBe(true);
		expect(component.campoInvalido('dataFim')).toBe(true);
	});

	it('não deve consultar quando Código da Campanha contiver caracteres não numéricos', () => {
		fixture.detectChanges();

		component.form.setValue({
			codigoCampanha: 'ABC123',
			dataInicio: '2026-08-01',
			dataFim: '2026-08-10'
		});

		component.onSubmit();
		fixture.detectChanges();

		expect(relatorioServiceMock.consultarRelatorio).not.toHaveBeenCalled();
		expect(component.campoInvalido('codigoCampanha')).toBe(true);
		expect(component.obterErroCampo('codigoCampanha')).toContain(
			'apenas números'
		);
	});

	it('não deve consultar quando Data do Fim for anterior à Data de Início', () => {
		fixture.detectChanges();

		component.form.setValue({
			codigoCampanha: '2026001',
			dataInicio: '2026-08-20',
			dataFim: '2026-08-10'
		});

		component.onSubmit();
		fixture.detectChanges();

		expect(relatorioServiceMock.consultarRelatorio).not.toHaveBeenCalled();
		expect(component.campoInvalido('dataFim')).toBe(true);
		expect(component.obterErroCampo('dataFim')).toContain(
			'anterior à Data de Início'
		);
	});

	it('deve salvar os detalhes da campanha e navegar para a tela /detalhes ao consultar com sucesso', () => {
		const navigateSpy = vi
			.spyOn(router, 'navigate')
			.mockResolvedValue(true);
		const response$ = new Subject<RelatorioSorteioResponseDTO>();
		relatorioServiceMock.consultarRelatorio.mockReturnValue(
			response$.asObservable()
		);

		fixture.detectChanges();

		component.form.setValue({
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		});

		component.onSubmit();
		fixture.detectChanges();

		const overlay = fixture.nativeElement.querySelector(
			'.fullscreen-loader-overlay'
		);
		expect(overlay).not.toBeNull();
		expect(overlay.textContent).toContain('Consultando relatório...');

		expect(relatorioServiceMock.consultarRelatorio).toHaveBeenCalledWith({
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		});

		const campanhaMock = {
			codigo: '2026001',
			nome: 'Sorteio Instantâneo Premiado - Edição Especial #2026001',
			quantidadeMaximaPremios: 300,
			quantidadePremiados: 120
		};

		response$.next({
			success: true,
			message: 'Consulta realizada com sucesso!',
			dados: {
				codigoCampanha: '2026001',
				dataInicio: '2026-01-01',
				dataFim: '2026-01-31'
			},
			campanha: campanhaMock
		});
		response$.complete();
		fixture.detectChanges();

		expect(
			fixture.nativeElement.querySelector('.fullscreen-loader-overlay')
		).toBeNull();
		expect(
			relatorioServiceMock.definirResultadoConsulta
		).toHaveBeenCalledWith({
			filtro: {
				codigoCampanha: '2026001',
				dataInicio: '2026-01-01',
				dataFim: '2026-01-31'
			},
			campanha: campanhaMock,
			message: 'Consulta realizada com sucesso!'
		});
		expect(navigateSpy).toHaveBeenCalledWith(['/detalhes']);
	});

	it('deve exibir erro quando o backend retornar falha HTTP', () => {
		relatorioServiceMock.consultarRelatorio.mockReturnValue(
			throwError(
				() =>
					new HttpErrorResponse({
						status: 400,
						error: {
							success: false,
							message: 'Existem campos inválidos na consulta enviada.',
							errors: {
								dataFim:
									'Data do Fim não pode ser anterior à Data de Início.'
							}
						}
					})
			)
		);

		fixture.detectChanges();

		component.form.setValue({
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		});

		component.onSubmit();
		fixture.detectChanges();

		expect(component.mensagemErro()).toBe(
			'Existem campos inválidos na consulta enviada.'
		);
		expect(component.errosBackend()).toContain(
			'Data do Fim não pode ser anterior à Data de Início.'
		);
	});

	it('deve limpar o formulário mantendo a data atual nos campos de data ao chamar limpar()', () => {
		fixture.detectChanges();

		const agora = new Date();
		const hojeEsperado = `${agora.getFullYear()}-${String(agora.getMonth() + 1).padStart(2, '0')}-${String(agora.getDate()).padStart(2, '0')}`;

		component.form.setValue({
			codigoCampanha: '2026001',
			dataInicio: '2026-01-01',
			dataFim: '2026-01-31'
		});
		component.mensagemSucesso.set('Ok');
		component.mensagemErro.set('Erro');

		component.limpar();

		expect(component.form.controls.codigoCampanha.value).toBe('');
		expect(component.form.controls.dataInicio.value).toBe(hojeEsperado);
		expect(component.form.controls.dataFim.value).toBe(hojeEsperado);
		expect(component.mensagemSucesso()).toBeNull();
		expect(component.mensagemErro()).toBeNull();
	});
});
