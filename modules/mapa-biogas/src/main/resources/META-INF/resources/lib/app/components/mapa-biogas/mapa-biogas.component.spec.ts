import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import {
	BRASIL_CENTRO_PADRAO,
	BRASIL_ZOOM_PADRAO,
	PlantaBiogasComLocalizacao
} from '../../models/mapa-biogas.model';
import {
	GoogleInfoWindowInstance,
	GoogleMapInstance,
	GoogleMapsLoaderService,
	GoogleMarkerInstance
} from '../../services/google-maps-loader.service';
import { PlantaBiogasService } from '../../services/planta-biogas.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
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

describe('MapaBiogasComponent', () => {
	describe('modo Mapa Interativo Google Maps (sem chave de API configurada)', () => {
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
							googleMapsApiKey: '',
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

		it('deve marcar TODAS as plantas no mapa imediatamente no primeiro carregamento', () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();

			const el: HTMLElement = fixture.nativeElement;
			const markers = el.querySelectorAll('[data-testid^="map-marker-"]');

			expect(fixture.componentInstance.modoMapa()).toBe('interativo');
			expect(
				el.querySelector('[data-testid="interactive-map-canvas"]')
			).toBeTruthy();
			expect(markers).toHaveLength(4);
			expect(
				el.querySelector('[data-testid="markers-legend"]')?.textContent
			).toContain('4 plantas marcadas');
		});

		it('deve atualizar os marcadores no mapa e enquadrar automaticamente ao filtrar por região e estado', () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();

			const el: HTMLElement = fixture.nativeElement;
			const comp = fixture.componentInstance;

			comp.onRegiaoChange('Sul');
			fixture.detectChanges();

			const markersSul = el.querySelectorAll('[data-testid^="map-marker-"]');
			expect(markersSul).toHaveLength(2);
			expect(el.querySelector('[data-testid="map-marker-1"]')).toBeTruthy();
			expect(el.querySelector('[data-testid="map-marker-2"]')).toBeTruthy();
			expect(el.querySelector('[data-testid="map-marker-16"]')).toBeNull();
			expect(comp.zoom()).toBeGreaterThan(BRASIL_ZOOM_PADRAO);
			expect(
				el.querySelector('[data-testid="markers-legend"]')?.textContent
			).toContain('2 plantas marcadas');

			comp.onEstadoChange('PR');
			fixture.detectChanges();

			const markersPR = el.querySelectorAll('[data-testid^="map-marker-"]');
			expect(markersPR).toHaveLength(1);
			expect(el.querySelector('[data-testid="map-marker-1"]')).toBeTruthy();

			comp.limparFiltros();
			fixture.detectChanges();

			expect(
				el.querySelectorAll('[data-testid^="map-marker-"]')
			).toHaveLength(4);
			expect(comp.zoom()).toBe(BRASIL_ZOOM_PADRAO);
		});

		it('deve abrir o popup e o card de detalhes ao clicar diretamente em um marcador no mapa', () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();

			const el: HTMLElement = fixture.nativeElement;
			const markerBtn = el.querySelector<HTMLButtonElement>(
				'[data-testid="map-marker-1"]'
			);
			markerBtn?.click();
			fixture.detectChanges();

			expect(fixture.componentInstance.plantaSelecionada()?.codigo).toBe(
				'BIO-PR-001'
			);
			expect(
				el.querySelector('[data-testid="map-marker-popup"]')?.textContent
			).toContain('BIO-PR-001');
			expect(
				el.querySelector('[data-testid="selected-plant-banner"]')?.textContent
			).toContain('Usina Biogás Itaipu');
		});

		it('deve filtrar por busca de código/nome e atualizar camada dos tiles', () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();

			const el: HTMLElement = fixture.nativeElement;
			const comp = fixture.componentInstance;

			comp.onBuscaInput('BIO-AM-001');
			fixture.detectChanges();

			expect(
				el.querySelectorAll('[data-testid^="map-marker-"]')
			).toHaveLength(1);
			expect(el.querySelector('[data-testid="map-marker-16"]')).toBeTruthy();

			comp.selecionarTipoMapa('satellite');
			fixture.detectChanges();

			const firstTile = el.querySelector<HTMLImageElement>('.map-tile');
			expect(firstTile?.src).toContain('lyrs=s');
		});
	});

	describe('modo Google Maps JavaScript API (com chave configurada)', () => {
		let mockMapInstance: GoogleMapInstance;
		let mockInfoWindow: GoogleInfoWindowInstance;
		let mapConstructorSpy: ReturnType<typeof vi.fn>;
		let markerConstructorSpy: ReturnType<typeof vi.fn>;
		let createdMarkers: GoogleMarkerInstance[];

		beforeEach(async () => {
			createdMarkers = [];
			mockMapInstance = {
				setCenter: vi.fn(),
				panTo: vi.fn(),
				setZoom: vi.fn(),
				setMapTypeId: vi.fn(),
				fitBounds: vi.fn(),
				getCenter: vi.fn(() => ({
					lat: () => BRASIL_CENTRO_PADRAO.lat,
					lng: () => BRASIL_CENTRO_PADRAO.lng
				})),
				getZoom: vi.fn(() => BRASIL_ZOOM_PADRAO),
				getMapTypeId: vi.fn(() => 'roadmap'),
				addListener: vi.fn(() => ({ remove: vi.fn() }))
			};

			mockInfoWindow = {
				setContent: vi.fn(),
				open: vi.fn(),
				close: vi.fn()
			};

			mapConstructorSpy = vi.fn(function () {
				return mockMapInstance;
			});

			markerConstructorSpy = vi.fn(function () {
				const marker: GoogleMarkerInstance = {
					setMap: vi.fn(),
					addListener: vi.fn(() => ({ remove: vi.fn() }))
				};
				createdMarkers.push(marker);
				return marker;
			});

			const infoWindowCtor = vi.fn(function () {
				return mockInfoWindow;
			});

			const boundsCtor = vi.fn(function () {
				return { extend: vi.fn() };
			});

			await TestBed.configureTestingModule({
				imports: [MapaBiogasComponent],
				providers: [
					provideZonelessChangeDetection(),
					{
						provide: PORTLET_CONFIG,
						useValue: {
							portletNamespace: '_mapabiogas_',
							listarPlantasUrl: '/mapa/plantas',
							googleMapsApiKey: 'AIzaTestKey',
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
					},
					{
						provide: GoogleMapsLoaderService,
						useValue: {
							load: vi.fn(() =>
								Promise.resolve({
									Map: mapConstructorSpy as any,
									Marker: markerConstructorSpy as any,
									InfoWindow: infoWindowCtor as any,
									LatLngBounds: boundsCtor as any
								})
							)
						}
					}
				]
			}).compileComponents();
		});

		it('deve criar marcadores para todas as plantas na carga inicial e atualizar ao filtrar por região', async () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();
			await Promise.resolve();
			fixture.detectChanges();

			expect(fixture.componentInstance.modoMapa()).toBe('js-api');
			expect(markerConstructorSpy).toHaveBeenCalledTimes(4);

			fixture.componentInstance.onRegiaoChange('Sul');
			fixture.detectChanges();

			expect(createdMarkers[0].setMap).toHaveBeenCalledWith(null);
			expect(markerConstructorSpy).toHaveBeenCalledTimes(6);
			expect(mockMapInstance.fitBounds).toHaveBeenCalledTimes(1);

			fixture.componentInstance.selecionarPlanta(MOCK_PLANTAS[0]);
			expect(mockMapInstance.panTo).toHaveBeenCalledWith({
				lat: -25.4081,
				lng: -54.5889
			});
			expect(mockInfoWindow.open).toHaveBeenCalledTimes(1);
		});
	});

	describe('fallback para Mapa Interativo quando a API JavaScript falhar', () => {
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
							googleMapsApiKey: 'AIzaInvalidKey',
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
					},
					{
						provide: GoogleMapsLoaderService,
						useValue: {
							load: vi.fn(() => Promise.reject(new Error('Network error')))
						}
					}
				]
			}).compileComponents();
		});

		it('deve ativar o modo interativo exibindo todos os marcadores e aviso ao usuário', async () => {
			const fixture = TestBed.createComponent(MapaBiogasComponent);
			fixture.detectChanges();
			await Promise.resolve();
			await Promise.resolve();
			fixture.detectChanges();

			const el: HTMLElement = fixture.nativeElement;
			expect(fixture.componentInstance.modoMapa()).toBe('interativo');
			expect(fixture.componentInstance.avisoFallback()).toBeTruthy();
			expect(el.querySelector('[data-testid="fallback-alert"]')).toBeTruthy();
			expect(
				el.querySelectorAll('[data-testid^="map-marker-"]')
			).toHaveLength(4);
		});
	});
});
