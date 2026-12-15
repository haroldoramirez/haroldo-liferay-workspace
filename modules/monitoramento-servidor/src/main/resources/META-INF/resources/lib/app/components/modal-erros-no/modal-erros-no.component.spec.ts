import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { criarClusterMock } from '../../testing/metricas.mock';
import { ModalErrosNoComponent } from './modal-erros-no.component';

describe('ModalErrosNoComponent', () => {
	it('deve listar os últimos erros do nó e filtrar entre 4xx e 5xx', async () => {
		await TestBed.configureTestingModule({
			imports: [ModalErrosNoComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();

		const no = criarClusterMock().nos[0];
		const fixture = TestBed.createComponent(ModalErrosNoComponent);
		fixture.componentRef.setInput('no', no);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		expect(el.textContent).toContain('Últimos Erros HTTP — Nó 01');
		expect(el.querySelectorAll('tbody tr').length).toBe(2);
		expect(el.textContent).toContain('/o/api/processar');
		expect(el.textContent).toContain('/web/guest/pagina-inexistente');

		fixture.componentInstance.definirFiltro('5XX');
		fixture.detectChanges();
		expect(el.querySelectorAll('tbody tr').length).toBe(1);
		expect(el.textContent).toContain('500');
		expect(el.textContent).not.toContain('/web/guest/pagina-inexistente');

		fixture.componentInstance.definirFiltro('4XX');
		fixture.detectChanges();
		expect(el.querySelectorAll('tbody tr').length).toBe(1);
		expect(el.textContent).toContain('404');
	});

	it('deve emitir evento de fechamento ao fechar a modal', async () => {
		await TestBed.configureTestingModule({
			imports: [ModalErrosNoComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();

		const no = criarClusterMock().nos[0];
		const fixture = TestBed.createComponent(ModalErrosNoComponent);
		fixture.componentRef.setInput('no', no);

		let fechou = false;
		fixture.componentInstance.fechar.subscribe(() => {
			fechou = true;
		});

		fixture.detectChanges();
		fixture.componentInstance.fecharModal();

		expect(fechou).toBe(true);
	});
});
