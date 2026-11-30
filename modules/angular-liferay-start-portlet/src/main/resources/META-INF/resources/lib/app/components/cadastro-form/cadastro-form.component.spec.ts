import { provideZonelessChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { appRoutes } from '../../app.routes';
import { CadastroResponseDTO, EstadosResponseDTO } from '../../models/cadastro.dto';
import { CadastroService } from '../../services/cadastro.service';
import { CadastroFormComponent } from './cadastro-form.component';

describe('CadastroFormComponent', () => {
	let fixture: ComponentFixture<CadastroFormComponent>;
	let component: CadastroFormComponent;
	let router: Router;
	let cadastroServiceMock: {
		obterEstados: ReturnType<typeof vi.fn>;
		enviarCadastro: ReturnType<typeof vi.fn>;
	};

	const estadosMock: EstadosResponseDTO = {
		success: true,
		message: 'Estados carregados com sucesso.',
		estados: [
			{ id: 12, sigla: 'AC', nome: 'Acre' },
			{ id: 35, sigla: 'SP', nome: 'São Paulo' }
		]
	};

	beforeEach(async () => {
		cadastroServiceMock = {
			obterEstados: vi.fn().mockReturnValue(of(estadosMock)),
			enviarCadastro: vi.fn()
		};

		await TestBed.configureTestingModule({
			imports: [CadastroFormComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideRouter(appRoutes),
				{ provide: CadastroService, useValue: cadastroServiceMock }
			]
		}).compileComponents();

		router = TestBed.inject(Router);
		fixture = TestBed.createComponent(CadastroFormComponent);
		component = fixture.componentInstance;
	});

	it('deve carregar os estados automaticamente ao inicializar e popular o select', async () => {
		fixture.detectChanges();
		await fixture.whenStable();

		expect(cadastroServiceMock.obterEstados).toHaveBeenCalledTimes(1);
		expect(component.estados().length).toBe(2);

		const options = Array.from(
			fixture.nativeElement.querySelectorAll('select#estado option')
		).map((opt) => (opt as HTMLOptionElement).textContent?.trim());

		expect(options).toContain('Acre (AC)');
		expect(options).toContain('São Paulo (SP)');
	});

	it('deve exibir animação em tela cheia enquanto os estados estão carregando', () => {
		const pending$ = new Subject<EstadosResponseDTO>();
		cadastroServiceMock.obterEstados.mockReturnValue(pending$.asObservable());

		fixture.detectChanges();

		const overlay = fixture.nativeElement.querySelector(
			'.fullscreen-loader-overlay'
		);
		expect(overlay).not.toBeNull();
		expect(overlay.textContent).toContain('Carregando estados...');

		pending$.next(estadosMock);
		pending$.complete();
		fixture.detectChanges();

		expect(
			fixture.nativeElement.querySelector('.fullscreen-loader-overlay')
		).toBeNull();
	});

	it('deve exibir erro na tela sem botão de tentar novamente quando falhar busca de estados', async () => {
		cadastroServiceMock.obterEstados.mockReturnValue(
			throwError(() => new Error('Serviço do IBGE indisponível'))
		);

		fixture.detectChanges();
		await fixture.whenStable();

		const alertEl = fixture.nativeElement.querySelector('.alert-estados');
		expect(alertEl).not.toBeNull();
		expect(alertEl.textContent).toContain('Serviço do IBGE indisponível');
		expect(fixture.nativeElement.querySelector('.btn-retry')).toBeNull();
	});

	it('não deve enviar o formulário quando houver campos inválidos', () => {
		fixture.detectChanges();

		component.onSubmit();

		expect(cadastroServiceMock.enviarCadastro).not.toHaveBeenCalled();
		expect(component.form.invalid).toBe(true);
		expect(component.campoInvalido('nomeRazaoSocial')).toBe(true);
		expect(component.campoInvalido('estado')).toBe(true);
	});

	it('deve enviar o DTO normalizado e exibir animação em tela cheia e resposta de sucesso', () => {
		const submit$ = new Subject<CadastroResponseDTO>();
		cadastroServiceMock.enviarCadastro.mockReturnValue(submit$.asObservable());

		fixture.detectChanges();

		component.form.setValue({
			nomeRazaoSocial: '  Maria da Silva  ',
			telefone: '(11) 98765-4321',
			cpfCnpj: '529.982.247-25',
			dataNascimento: '1990-05-15',
			estado: 'SP'
		});

		component.onSubmit();
		fixture.detectChanges();

		const overlay = fixture.nativeElement.querySelector(
			'.fullscreen-loader-overlay'
		);
		expect(overlay).not.toBeNull();
		expect(overlay.textContent).toContain('Enviando cadastro...');

		expect(cadastroServiceMock.enviarCadastro).toHaveBeenCalledWith({
			nomeRazaoSocial: 'Maria da Silva',
			telefone: '11987654321',
			cpfCnpj: '52998224725',
			dataNascimento: '1990-05-15',
			estado: 'SP'
		});

		submit$.next({
			success: true,
			message: 'Cadastro salvo com sucesso!',
			hash: 'b'.repeat(64),
			dados: {
				nomeRazaoSocial: 'Maria da Silva',
				telefone: '11987654321',
				cpfCnpj: '52998224725',
				dataNascimento: '1990-05-15',
				estado: 'SP',
				hash: 'b'.repeat(64)
			}
		});
		submit$.complete();
		fixture.detectChanges();

		expect(
			fixture.nativeElement.querySelector('.fullscreen-loader-overlay')
		).toBeNull();
		expect(component.mensagemSucesso()).toBe('Cadastro salvo com sucesso!');
		expect(component.hashRequisicao()).toBe('b'.repeat(64));
		expect(component.dadosRetornados()?.hash).toBe('b'.repeat(64));
		expect(fixture.nativeElement.textContent).toContain('b'.repeat(64));
	});

	it('deve navegar para a página de teste de rotas ao clicar no botão Testar Rotas', () => {
		const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
		fixture.detectChanges();

		const btn = fixture.nativeElement.querySelector(
			'.btn-route-test'
		) as HTMLButtonElement;
		btn.click();

		expect(navigateSpy).toHaveBeenCalledWith(['/teste-rotas'], {
			queryParams: { origem: 'formulario' }
		});
	});
});
