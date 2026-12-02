import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';
import {
	BRASIL_CENTRO_PADRAO,
	BRASIL_ZOOM_PADRAO,
	PlantaBiogasComLocalizacao
} from '../../models/mapa-biogas.model';
import { PlantaBiogasService } from '../../services/planta-biogas.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import { MapaOpenlayersComponent } from '../mapa-openlayers/mapa-openlayers.component';
import { MapaBiogasComponent } from './mapa-biogas.component';

const MOCK_PLANTAS: PlantaBiogasComLocalizacao[] = [
	{
		id: 1,
		nome: 'Usina Biogás Itaipu — Foz do Iguaçu',
		latitude: -25.4081,
		longitude: -54.5889,
		codigo: 'BIO-PR-001',
		estado: 'PR',
		estadoNome: 'Paraná',
		regiao: 'Sul'
	},
	{
		id: 2,
		nome: 'Unidade Biogás Chapecó',
		latitude: -27.1004,
		longitude: -52.6152,
		codigo: 'BIO-SC-001',
		estado: 'SC',
		estadoNome: 'Santa Catarina',
		regiao: 'Sul'
	},
	{
		id: 5,
		nome: 'Usina Biogás Ribeirão Preto',
		latitude: -21.1775,
		longitude: -47.8103,
		codigo: 'BIO-SP-001',
		estado: 'SP',
		estadoNome: 'São Paulo',
		regiao: 'Sudeste'
	},
	{
		id: 16,
		nome: 'Planta Biogás Manaus',
		latitude: -3.119,
		longitude: -60.0217,
		codigo: 'BIO-AM-001',
		estado: 'AM',
		estadoNome: 'Amazonas',
		regiao: 'Norte'
	}
];

describe('MapaBiogasComponent (OpenLayers)', () => {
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
			imports: [MapaBiogasComponent],
			providers: [
				provideZonelessChangeDetection(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						portletNamespace: '_mapabiogas_',
						listarPlantasUrl: '/mapa/plantas',
						defaultLat: BRASIL_CENTRO_PADRAO.lat,
						defaultLng: BRASIL_CENTRO_PADRAO.lng,
						defaultZoom: BRASIL_ZOOM_PADRAO
					}
				},
				{
					provide: PlantaBiogasService,
					useValue: {
						listarPlantas: vi.fn(() => of(MOCK_PLANTAS))
					}
				}
			]
		}).compileComponents();
	});

	it('deve marcar todas as plantas no mapa OpenLayers imediatamente no primeiro carregamento', () => {
		const fixture = TestBed.createComponent(MapaBiogasComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const olComponent = fixture.debugElement.query(
			By.directive(MapaOpenlayersComponent)
		).componentInstance as MapaOpenlayersComponent;

		expect(
			el.querySelector('[data-testid="map-mode-badge"]')?.textContent?.trim()
		).toBe('OpenLayers');
		expect(
			el.querySelector('[data-testid="openlayers-map-canvas"]')
		).toBeTruthy();
		expect(olComponent.obterFeaturesMarcadas()).toHaveLength(4);
		expect(
			el.querySelector('[data-testid="markers-legend"]')?.textContent
		).toContain('4 plantas marcadas');
	});

	it('deve atualizar os marcadores no OpenLayers ao filtrar por região, estado e ao limpar filtros', () => {
		const fixture = TestBed.createComponent(MapaBiogasComponent);
		fixture.detectChanges();

		const comp = fixture.componentInstance;
		const olComponent = fixture.debugElement.query(
			By.directive(MapaOpenlayersComponent)
		).componentInstance as MapaOpenlayersComponent;

		comp.onRegiaoChange('Sul');
		fixture.detectChanges();

		expect(olComponent.obterFeaturesMarcadas()).toHaveLength(2);
		expect(
			olComponent.obterFeaturesMarcadas().map((f) => f.getId())
		).toEqual([1, 2]);
		expect(comp.estadosDisponiveis().every((e) => e.regiao === 'Sul')).toBe(
			true
		);

		comp.onEstadoChange('PR');
		fixture.detectChanges();

		expect(olComponent.obterFeaturesMarcadas()).toHaveLength(1);
		expect(olComponent.obterFeaturesMarcadas()[0].getId()).toBe(1);

		comp.limparFiltros();
		fixture.detectChanges();

		expect(olComponent.obterFeaturesMarcadas()).toHaveLength(4);
		expect(comp.zoom()).toBe(BRASIL_ZOOM_PADRAO);
	});

	it('deve selecionar uma planta na lista lateral e exibir popup no OpenLayers e banner de detalhes', () => {
		const fixture = TestBed.createComponent(MapaBiogasComponent);
		fixture.detectChanges();

		const el: HTMLElement = fixture.nativeElement;
		const btnPlanta = el.querySelector<HTMLButtonElement>(
			'[data-testid="planta-item-1"]'
		);
		btnPlanta?.click();
		fixture.detectChanges();

		expect(fixture.componentInstance.plantaSelecionada()?.codigo).toBe(
			'BIO-PR-001'
		);
		expect(fixture.componentInstance.zoom()).toBe(12);
		expect(
			el.querySelector('[data-testid="map-marker-popup"]')?.textContent
		).toContain('BIO-PR-001');
		expect(
			el.querySelector('[data-testid="selected-plant-banner"]')?.textContent
		).toContain('Usina Biogás Itaipu');
	});

	it('deve filtrar por busca de código/nome e alternar camadas abertas do OpenLayers', () => {
		const fixture = TestBed.createComponent(MapaBiogasComponent);
		fixture.detectChanges();

		const comp = fixture.componentInstance;
		const olComponent = fixture.debugElement.query(
			By.directive(MapaOpenlayersComponent)
		).componentInstance as MapaOpenlayersComponent;

		comp.onBuscaInput('BIO-AM-001');
		fixture.detectChanges();

		expect(olComponent.obterFeaturesMarcadas()).toHaveLength(1);
		expect(olComponent.obterFeaturesMarcadas()[0].getId()).toBe(16);

		comp.selecionarCamada('carto-light');
		fixture.detectChanges();

		expect(olComponent.obterCamadaVisivel()).toBe('carto-light');
		expect(comp.camadaAtivaLabel()).toBe('CARTO Claro');
	});
});
