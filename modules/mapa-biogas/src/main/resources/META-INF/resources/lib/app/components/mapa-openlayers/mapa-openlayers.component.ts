import {
	AfterViewInit,
	Component,
	ElementRef,
	OnDestroy,
	ViewEncapsulation,
	computed,
	effect,
	input,
	output,
	signal,
	viewChild
} from '@angular/core';
import Feature from 'ol/Feature';
import OlMap from 'ol/Map';
import Overlay from 'ol/Overlay';
import View from 'ol/View';
import { defaults as defaultControls } from 'ol/control/defaults';
import ScaleLine from 'ol/control/ScaleLine';
import { isEmpty as isExtentEmpty } from 'ol/extent';
import Point from 'ol/geom/Point';
import TileLayer from 'ol/layer/Tile';
import VectorLayer from 'ol/layer/Vector';
import { fromLonLat, toLonLat } from 'ol/proj';
import OSM from 'ol/source/OSM';
import VectorSource from 'ol/source/Vector';
import XYZ from 'ol/source/XYZ';
import CircleStyle from 'ol/style/Circle';
import Fill from 'ol/style/Fill';
import Stroke from 'ol/style/Stroke';
import Style from 'ol/style/Style';
import Text from 'ol/style/Text';
import {
	CamadaMapaOpenLayers,
	CoordenadasGeograficas,
	PlantaBiogasComLocalizacao
} from '../../models/mapa-biogas.model';

const MIN_ZOOM = 3;
const MAX_ZOOM = 18;
const PLANTA_FOCO_ZOOM = 12;

@Component({
	selector: 'app-mapa-openlayers',
	standalone: true,
	templateUrl: './mapa-openlayers.component.html',
	styleUrl: './mapa-openlayers.component.css',
	encapsulation: ViewEncapsulation.None
})
export class MapaOpenlayersComponent implements AfterViewInit, OnDestroy {
	readonly centro = input.required<CoordenadasGeograficas>();
	readonly zoom = input.required<number>();
	readonly camada = input.required<CamadaMapaOpenLayers>();
	readonly plantas = input.required<readonly PlantaBiogasComLocalizacao[]>();
	readonly plantaSelecionadaId = input<number | null>(null);
	readonly contextoLabel = input<string>('Brasil');
	readonly ajustarEnquadramentoTick = input<number>(0);

	readonly centroChange = output<CoordenadasGeograficas>();
	readonly zoomChange = output<number>();
	readonly plantaClick = output<PlantaBiogasComLocalizacao>();
	readonly fecharPopup = output<void>();

	readonly mapContainer =
		viewChild<ElementRef<HTMLDivElement>>('olMapContainer');
	readonly popupContainer =
		viewChild<ElementRef<HTMLDivElement>>('olPopupContainer');

	readonly hoverPlanta = signal<PlantaBiogasComLocalizacao | null>(null);
	readonly hoverPosicao = signal<{ x: number; y: number } | null>(null);
	readonly marcadoresNoMapa = signal<number>(0);

	readonly plantaSelecionada = computed<PlantaBiogasComLocalizacao | null>(
		() => {
			const id = this.plantaSelecionadaId();
			if (id === null) {
				return null;
			}
			return this.plantas().find((item) => item.id === id) ?? null;
		}
	);

	private map: OlMap | null = null;
	private view: View | null = null;
	private popupOverlay: Overlay | null = null;
	private vectorSource: VectorSource<Feature<Point>> | null = null;
	private vectorLayer: VectorLayer<VectorSource<Feature<Point>>> | null = null;
	private baseLayers = new Map<CamadaMapaOpenLayers, TileLayer<OSM | XYZ>>();
	private styleCache = new Map<string, Style>();
	private resizeObserver: ResizeObserver | null = null;
	private syncingFromMap = false;
	private lastFitTick = 0;

	constructor() {
		effect(() => {
			const camadaAtual = this.camada();
			this.atualizarCamadaBase(camadaAtual);
		});

		effect(() => {
			const lista = this.plantas();
			const fitTick = this.ajustarEnquadramentoTick();
			const deveEnquadrar = fitTick !== this.lastFitTick;
			this.lastFitTick = fitTick;
			this.atualizarMarcadores(lista, deveEnquadrar);
		});

		effect(() => {
			const selecionada = this.plantaSelecionada();
			this.atualizarSelecaoEPopup(selecionada);
		});

		effect(() => {
			const centroAtual = this.centro();
			const zoomAtual = this.zoom();
			if (!this.view || this.syncingFromMap) {
				return;
			}
			const currentCenter = this.view.getCenter();
			const targetCenter = fromLonLat([centroAtual.lng, centroAtual.lat]);
			const centerChanged =
				!currentCenter ||
				Math.abs(currentCenter[0] - targetCenter[0]) > 1 ||
				Math.abs(currentCenter[1] - targetCenter[1]) > 1;
			const currentZoom = this.view.getZoom();
			const zoomChanged =
				currentZoom === undefined ||
				Math.abs(currentZoom - zoomAtual) > 0.05;

			if (centerChanged) {
				this.view.setCenter(targetCenter);
			}
			if (zoomChanged) {
				this.view.setZoom(zoomAtual);
			}
		});
	}

	ngAfterViewInit(): void {
		this.inicializarMapaOpenLayers();
	}

	ngOnDestroy(): void {
		this.resizeObserver?.disconnect();
		this.resizeObserver = null;
		if (this.map) {
			this.map.setTarget(undefined);
			this.map = null;
		}
		this.view = null;
		this.popupOverlay = null;
		this.vectorSource = null;
		this.vectorLayer = null;
		this.baseLayers.clear();
		this.styleCache.clear();
	}

	obterFeaturesMarcadas(): Feature<Point>[] {
		return this.vectorSource ? this.vectorSource.getFeatures() : [];
	}

	obterCamadaVisivel(): CamadaMapaOpenLayers | null {
		for (const [key, layer] of this.baseLayers.entries()) {
			if (layer.getVisible()) {
				return key;
			}
		}
		return null;
	}

	obterLinkOpenStreetMap(planta: PlantaBiogasComLocalizacao): string {
		return `https://www.openstreetmap.org/?mlat=${planta.latitude}&mlon=${planta.longitude}#map=13/${planta.latitude}/${planta.longitude}`;
	}

	private inicializarMapaOpenLayers(): void {
		const target = this.mapContainer()?.nativeElement;
		if (!target) {
			return;
		}

		const osmLayer = new TileLayer({
			source: new OSM(),
			visible: this.camada() === 'osm'
		});

		const cartoLightLayer = new TileLayer({
			source: new XYZ({
				url: 'https://{a-d}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}.png',
				attributions:
					'© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap</a> contributors © <a href="https://carto.com/attributions" target="_blank" rel="noopener noreferrer">CARTO</a>',
				crossOrigin: 'anonymous'
			}),
			visible: this.camada() === 'carto-light'
		});

		const sateliteLayer = new TileLayer({
			source: new XYZ({
				url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
				attributions: 'Tiles © Esri — World Imagery',
				crossOrigin: 'anonymous'
			}),
			visible: this.camada() === 'satelite'
		});

		const relevoLayer = new TileLayer({
			source: new XYZ({
				url: 'https://{a-c}.tile.opentopomap.org/{z}/{x}/{y}.png',
				attributions:
					'© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap</a> contributors, SRTM | © <a href="https://opentopomap.org" target="_blank" rel="noopener noreferrer">OpenTopoMap</a>',
				crossOrigin: 'anonymous'
			}),
			visible: this.camada() === 'relevo'
		});

		this.baseLayers.set('osm', osmLayer);
		this.baseLayers.set('carto-light', cartoLightLayer);
		this.baseLayers.set('satelite', sateliteLayer);
		this.baseLayers.set('relevo', relevoLayer);

		this.vectorSource = new VectorSource<Feature<Point>>();
		this.vectorLayer = new VectorLayer({
			source: this.vectorSource,
			style: (feature) => this.obterEstiloMarcador(feature as Feature<Point>)
		});

		const centroInicial = this.centro();
		this.view = new View({
			center: fromLonLat([centroInicial.lng, centroInicial.lat]),
			zoom: this.zoom(),
			minZoom: MIN_ZOOM,
			maxZoom: MAX_ZOOM
		});

		const popupEl = this.popupContainer()?.nativeElement;
		this.popupOverlay = new Overlay({
			element: popupEl,
			positioning: 'bottom-center',
			stopEvent: true,
			offset: [0, -20],
			autoPan: {
				animation: {
					duration: 220
				}
			}
		});

		this.map = new OlMap({
			target,
			layers: [
				osmLayer,
				cartoLightLayer,
				sateliteLayer,
				relevoLayer,
				this.vectorLayer
			],
			view: this.view,
			overlays: [this.popupOverlay],
			controls: defaultControls({
				zoom: false,
				rotate: false,
				attributionOptions: { collapsible: false }
			}).extend([new ScaleLine({ units: 'metric' })])
		});

		this.map.on('singleclick', (event) => {
			const feature = this.map?.forEachFeatureAtPixel(
				event.pixel,
				(item) => item
			) as Feature<Point> | undefined;

			const planta = feature?.get('planta') as
				| PlantaBiogasComLocalizacao
				| undefined;

			if (planta) {
				this.plantaClick.emit(planta);
			}
		});

		this.map.on('pointermove', (event) => {
			if (event.dragging || !this.map) {
				this.hoverPlanta.set(null);
				return;
			}

			const feature = this.map.forEachFeatureAtPixel(
				event.pixel,
				(item) => item
			) as Feature<Point> | undefined;

			const planta = feature?.get('planta') as
				| PlantaBiogasComLocalizacao
				| undefined;

			const viewportEl = this.map.getTargetElement();
			if (viewportEl) {
				viewportEl.style.cursor = planta ? 'pointer' : '';
			}

			if (planta) {
				this.hoverPlanta.set(planta);
				this.hoverPosicao.set({
					x: event.pixel[0],
					y: event.pixel[1]
				});
			} else {
				this.hoverPlanta.set(null);
				this.hoverPosicao.set(null);
			}
		});

		this.map.on('moveend', () => {
			if (!this.view) {
				return;
			}
			const rawCenter = this.view.getCenter();
			const rawZoom = this.view.getZoom();

			this.syncingFromMap = true;
			try {
				if (rawCenter) {
					const [lng, lat] = toLonLat(rawCenter);
					this.centroChange.emit({ lat, lng });
				}
				if (typeof rawZoom === 'number') {
					this.zoomChange.emit(Math.round(rawZoom));
				}
			} finally {
				this.syncingFromMap = false;
			}
		});

		if (typeof ResizeObserver !== 'undefined') {
			this.resizeObserver = new ResizeObserver(() => {
				this.map?.updateSize();
			});
			this.resizeObserver.observe(target);
		}

		// Garante que todos os marcadores já carregados sejam plotados imediatamente
		this.atualizarMarcadores(this.plantas(), false);
		this.atualizarSelecaoEPopup(this.plantaSelecionada());
	}

	private atualizarCamadaBase(camada: CamadaMapaOpenLayers): void {
		for (const [key, layer] of this.baseLayers.entries()) {
			layer.setVisible(key === camada);
		}
	}

	private atualizarMarcadores(
		plantas: readonly PlantaBiogasComLocalizacao[],
		enquadrar: boolean
	): void {
		if (!this.vectorSource) {
			return;
		}

		this.vectorSource.clear();

		const features = plantas.map((planta) => {
			const feature = new Feature({
				geometry: new Point(fromLonLat([planta.longitude, planta.latitude])),
				planta
			});
			feature.setId(planta.id);
			return feature;
		});

		this.vectorSource.addFeatures(features);
		this.marcadoresNoMapa.set(features.length);

		if (enquadrar && this.view && features.length > 0) {
			if (features.length === 1) {
				const unica = plantas[0];
				const coord = fromLonLat([unica.longitude, unica.latitude]);
				this.view.setCenter(coord);
				this.view.setZoom(PLANTA_FOCO_ZOOM);
			} else {
				const extent = this.vectorSource.getExtent();
				if (!isExtentEmpty(extent)) {
					this.view.fit(extent, {
						padding: [64, 64, 64, 64],
						maxZoom: PLANTA_FOCO_ZOOM,
						duration: 0
					});
				}
			}
		}
	}

	private atualizarSelecaoEPopup(
		selecionada: PlantaBiogasComLocalizacao | null
	): void {
		this.vectorLayer?.changed();

		if (!this.popupOverlay) {
			return;
		}

		if (!selecionada) {
			this.popupOverlay.setPosition(undefined);
			return;
		}

		const coord = fromLonLat([selecionada.longitude, selecionada.latitude]);
		this.popupOverlay.setPosition(coord);
	}

	private obterEstiloMarcador(feature: Feature<Point>): Style {
		const planta = feature.get('planta') as
			| PlantaBiogasComLocalizacao
			| undefined;
		const uf = planta?.estado ?? 'BR';
		const selecionado =
			planta !== undefined && planta.id === this.plantaSelecionadaId();
		const cacheKey = `${uf}-${selecionado ? 'sel' : 'std'}`;

		const cached = this.styleCache.get(cacheKey);
		if (cached) {
			return cached;
		}

		const style = new Style({
			image: new CircleStyle({
				radius: selecionado ? 16 : 13,
				fill: new Fill({
					color: selecionado ? '#0b5fff' : '#15803d'
				}),
				stroke: new Stroke({
					color: '#ffffff',
					width: selecionado ? 3 : 2.2
				})
			}),
			text: new Text({
				text: uf,
				font: selecionado
					? '700 11px system-ui, -apple-system, sans-serif'
					: '700 10px system-ui, -apple-system, sans-serif',
				fill: new Fill({
					color: '#ffffff'
				}),
				offsetY: 0.5
			}),
			zIndex: selecionado ? 100 : 10
		});

		this.styleCache.set(cacheKey, style);
		return style;
	}
}
