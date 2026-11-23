import { provideZonelessChangeDetection } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { appRoutes } from '../../app.routes';
import { TesteRotasComponent } from './teste-rotas.component';

describe('TesteRotasComponent', () => {
	let fixture: ComponentFixture<TesteRotasComponent>;
	let component: TesteRotasComponent;
	let router: Router;

	beforeEach(async () => {
		await TestBed.configureTestingModule({
			imports: [TesteRotasComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideRouter(appRoutes),
				{
					provide: ActivatedRoute,
					useValue: {
						snapshot: {
							queryParamMap: convertToParamMap({ origem: 'formulario' })
						}
					}
				}
			]
		}).compileComponents();

		router = TestBed.inject(Router);
		fixture = TestBed.createComponent(TesteRotasComponent);
		component = fixture.componentInstance;
		fixture.detectChanges();
	});

	it('deve exibir o parâmetro de origem recebido na rota', () => {
		expect(component.origem()).toBe('formulario');
		expect(fixture.nativeElement.textContent).toContain('formulario');
	});

	it('deve navegar de volta para a rota inicial ao clicar em Voltar para o Cadastro', () => {
		const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

		const btn = fixture.nativeElement.querySelector(
			'button.btn-primary'
		) as HTMLButtonElement;
		btn.click();

		expect(navigateSpy).toHaveBeenCalledWith(['/']);
	});
});
