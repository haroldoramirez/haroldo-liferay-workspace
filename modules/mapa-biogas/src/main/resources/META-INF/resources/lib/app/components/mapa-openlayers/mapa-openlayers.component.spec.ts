import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
	BRASIL_CENTRO_PADRAO,
	BRASIL_ZOOM_PADRAO,
	PlantaBiogasComLocalizacao
} from '../../models/mapa-biogas.model';
import { MapaOpenlayersComponent } from './mapa-openlayers.component';

const MOCK_PLANTAS: PlantaBiogasComLocalizacao[] = [
	{
		id: 1,
		nome: 'Usina Biogás Itaipu',
		latitude: -25.4081,
		longitude: -54.5889,
		codigo: 'BIO-PR-001',
		estado: 'PR',
		estadoNome: 'Paraná',
		regiao: 'Sul'
	},
	{
		id: 2,
		nome: 'Planta Biogás Manaus',
		latitude: -3.119,
		longitude: -60.0217,
		codigo: 'BIO-AM-001',
		estado: 'AM',
		estadoNome: 'Amazonas',
		regiao: 'Norte'
	}
];

describe('MapaOpenlayersComponent', () => {
	beforeAll(() => {
		if (typeof globalThis.ResizeObserver === 'undefined') {
			globalThis.ResizeObserver = class {
				observe(): void {}
				unobserve(): void {}
				disconnect(): void {}
			};
		}
	});

	beforeEach(async () => {
		await TestBed.configureTestingModule({
			imports: [MapaOpenlayersComponent],
			providers: [provideZonelessChangeDetection()]
		}).compileComponents();
	});

	it('deve inicializar o mapa OpenLayers plotando todas as plantas na camada vetorial', () => {
		const fixture = TestBed.createComponent(MapaOpenlayersComponent);
		fixture.componentRef.setInput('centro', BRASIL_CENTRO_PADRAO);
		fixture.componentRef.setInput('zoom', BRASIL_ZOOM_PADRAO);
		fixture.componentRef.setInput('camada', 'osm');
		fixture.componentRef.setInput('plantas', MOCK_PLANTAS);
		fixture.detectChanges();

		const comp = fixture.componentInstance;
		expect(comp.obterFeaturesMarcadas()).toHaveLength(2);
		expect(comp.marcadoresNoMapa()).toBe(2);
		expect(comp.obterCamadaVisivel()).toBe('osm');
	});

	it('deve alternar a camada base visível e atualizar os marcadores quando a lista mudar', () => {
		const fixture = TestBed.createComponent(MapaOpenlayersComponent);
		fixture.componentRef.setInput('centro', BRASIL_CENTRO_PADRAO);
		fixture.componentRef.setInput('zoom', BRASIL_ZOOM_PADRAO);
		fixture.componentRef.setInput('camada', 'osm');
		fixture.componentRef.setInput('plantas', MOCK_PLANTAS);
		fixture.detectChanges();

		fixture.componentRef.setInput('camada', 'satelite');
		fixture.componentRef.setInput('plantas', [MOCK_PLANTAS[0]]);
		fixture.componentRef.setInput('ajustarEnquadramentoTick', 1);
		fixture.detectChanges();

		const comp = fixture.componentInstance;
		expect(comp.obterCamadaVisivel()).toBe('satelite');
		expect(comp.obterFeaturesMarcadas()).toHaveLength(1);
		expect(comp.obterFeaturesMarcadas()[0].getId()).toBe(1);
	});

	it('deve exibir o popup do OpenLayers quando uma planta estiver selecionada', () => {
		const fixture = TestBed.createComponent(MapaOpenlayersComponent);
		fixture.componentRef.setInput('centro', BRASIL_CENTRO_PADRAO);
		fixture.componentRef.setInput('zoom', BRASIL_ZOOM_PADRAO);
		fixture.componentRef.setInput('camada', 'osm');
		fixture.componentRef.setInput('plantas', MOCK_PLANTAS);
		fixture.componentRef.setInput('plantaSelecionadaId', 1);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const popup = el.querySelector('[data-testid="map-marker-popup"]');
		expect(popup?.textContent).toContain('Usina Biogás Itaipu');
		expect(popup?.textContent).toContain('BIO-PR-001');
	});
});
