import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { PortletConfig } from '../../models/server-metrics.model';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { UsuarioAutenticadoComponent } from './usuario-autenticado.component';

describe('UsuarioAutenticadoComponent', () => {
	async function createWithConfig(config: PortletConfig) {
		await TestBed.configureTestingModule({
			imports: [UsuarioAutenticadoComponent],
			providers: [
				provideZonelessChangeDetection(),
				{ provide: PORTLET_CONFIG, useValue: config }
			]
		}).compileComponents();

		const fixture = TestBed.createComponent(UsuarioAutenticadoComponent);
		fixture.detectChanges();
		return fixture;
	}

	it('deve exibir nome, email e iniciais quando o usuário estiver autenticado', async () => {
		const fixture = await createWithConfig({
			obterMetricasUrl: '',
			executarGcUrl: '',
			pageToken: '',
			portletNamespace: '',
			usuario: {
				autenticado: true,
				nome: 'Haroldo Silva',
				email: 'haroldo@exemplo.com'
			}
		});

		const banner = fixture.nativeElement.querySelector('.usuario-banner');
		expect(banner).not.toBeNull();
		expect(banner.textContent).toContain('Haroldo Silva');
		expect(banner.textContent).toContain('haroldo@exemplo.com');
		expect(
			fixture.nativeElement.querySelector('.usuario-avatar')?.textContent?.trim()
		).toBe('HS');
	});

	it('não deve renderizar o banner quando o usuário não estiver autenticado', async () => {
		const fixture = await createWithConfig({
			obterMetricasUrl: '',
			executarGcUrl: '',
			pageToken: '',
			portletNamespace: '',
			usuario: {
				autenticado: false,
				nome: '',
				email: ''
			}
		});

		expect(fixture.nativeElement.querySelector('.usuario-banner')).toBeNull();
	});
});
