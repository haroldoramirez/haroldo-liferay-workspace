import {
	AfterViewInit,
	Component,
	ElementRef,
	OnDestroy,
	computed,
	input,
	output,
	signal,
	viewChild
} from '@angular/core';
import {
	CoordenadasGeograficas,
	PlantaBiogasComLocalizacao,
	TipoMapaGoogle
} from '../../models/mapa-biogas.model';
import {
	TileMapa,
	computeVisibleTiles,
	latLngToWorldPixel,
	projectLatLngToViewport,
	worldPixelToLatLng
} from '../../utils/web-mercator.util';

export interface MarcadorProjetado {
	planta: PlantaBiogasComLocalizacao;
	left: number;
	top: number;
	visivel: boolean;
}

const DEFAULT_WIDTH = 860;
const DEFAULT_HEIGHT = 560;
const MIN_ZOOM = 3;
const MAX_ZOOM = 18;

@Component({
	selector: 'app-mapa-interativo',
	standalone: true,
	templateUrl: './mapa-interativo.component.html',
	styleUrl: './mapa-interativo.component.css'
})
export class MapaInterativoComponent implements AfterViewInit, OnDestroy {
	readonly centro = input.required<CoordenadasGeograficas>();
	readonly zoom = input.required<number>();
	readonly tipoMapa = input.required<TipoMapaGoogle>();
	readonly plantas = input.required<readonly PlantaBiogasComLocalizacao[]>();
	readonly plantaSelecionadaId = input<number | null>(null);
	readonly contextoLabel = input<string>('Brasil');

	readonly centroChange = output<CoordenadasGeograficas>();
	readonly zoomChange = output<number>();
	readonly plantaClick = output<PlantaBiogasComLocalizacao>();
	readonly fecharPopup = output<void>();
	readonly viewportChange = output<{ width: number; height: number }>();

	readonly containerRef =
		viewChild<ElementRef<HTMLDivElement>>('mapContainer');

	readonly viewportWidth = signal<number>(DEFAULT_WIDTH);
	readonly viewportHeight = signal<number>(DEFAULT_HEIGHT);
	readonly arrastando = signal<boolean>(false);
	readonly tilesUsandoFallback = signal<boolean>(false);

	readonly tiles = computed<TileMapa[]>(() =>
		computeVisibleTiles(
			this.centro(),
			this.zoom(),
			this.viewportWidth(),
			this.viewportHeight(),
			this.tipoMapa()
		)
	);

	readonly marcadores = computed<MarcadorProjetado[]>(() => {
		const centro = this.centro();
		const zoom = this.zoom();
		const width = this.viewportWidth();
		const height = this.viewportHeight();

		return this.plantas().map((planta) => {
			const pos = projectLatLngToViewport(
				{ lat: planta.latitude, lng: planta.longitude },
				centro,
				zoom,
				width,
				height
			);
			const visivel =
				pos.x >= -40 &&
				pos.x <= width + 40 &&
				pos.y >= -40 &&
				pos.y <= height + 40;

			return {
				planta,
				left: pos.x,
				top: pos.y,
				visivel
			};
		});
	});

	readonly marcadorSelecionado = computed<MarcadorProjetado | null>(() => {
		const id = this.plantaSelecionadaId();
		if (id === null) {
			return null;
		}
		return (
			this.marcadores().find((item) => item.planta.id === id) ?? null
		);
	});

	readonly popupStyle = computed<{ left: number; top: number } | null>(() => {
		const sel = this.marcadorSelecionado();
		if (!sel) {
			return null;
		}
		const maxLeft = Math.max(this.viewportWidth() - 150, 150);
		const clampedLeft = Math.max(150, Math.min(maxLeft, sel.left));
		const clampedTop = Math.max(135, Math.min(this.viewportHeight() - 24, sel.top - 34));
		return { left: clampedLeft, top: clampedTop };
	});

	private resizeObserver: ResizeObserver | null = null;
	private dragStartPointer: { x: number; y: number } | null = null;
	private dragStartWorld: { x: number; y: number } | null = null;
	private dragMoved = false;

	ngAfterViewInit(): void {
		this.atualizarDimensoes();

		const el = this.containerRef()?.nativeElement;
		if (el && typeof ResizeObserver !== 'undefined') {
			this.resizeObserver = new ResizeObserver(() => {
				this.atualizarDimensoes();
			});
			this.resizeObserver.observe(el);
		}
	}

	ngOnDestroy(): void {
		this.resizeObserver?.disconnect();
		this.resizeObserver = null;
	}

	onTileError(event: Event, tile: TileMapa): void {
		const img = event.target as HTMLImageElement | null;
		if (!img || img.dataset['fallbackApplied'] === 'true') {
			return;
		}
		img.dataset['fallbackApplied'] = 'true';
		img.src = tile.fallbackUrl;
		this.tilesUsandoFallback.set(true);
	}

	onPointerDown(event: PointerEvent): void {
		const target = event.target as HTMLElement | null;
		if (target?.closest('button, a, .map-popup')) {
			return;
		}

		this.dragStartPointer = { x: event.clientX, y: event.clientY };
		const c = this.centro();
		this.dragStartWorld = latLngToWorldPixel(c.lat, c.lng, this.zoom());
		this.dragMoved = false;
		this.arrastando.set(true);

		const container = this.containerRef()?.nativeElement;
		container?.setPointerCapture?.(event.pointerId);
	}

	onPointerMove(event: PointerEvent): void {
		if (!this.dragStartPointer || !this.dragStartWorld) {
			return;
		}

		const dx = event.clientX - this.dragStartPointer.x;
		const dy = event.clientY - this.dragStartPointer.y;

		if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
			this.dragMoved = true;
		}

		const novoCentro = worldPixelToLatLng(
			this.dragStartWorld.x - dx,
			this.dragStartWorld.y - dy,
			this.zoom()
		);
		this.centroChange.emit(novoCentro);
	}

	onPointerUp(event: PointerEvent): void {
		if (!this.dragStartPointer) {
			return;
		}

		const container = this.containerRef()?.nativeElement;
		container?.releasePointerCapture?.(event.pointerId);

		this.dragStartPointer = null;
		this.dragStartWorld = null;
		this.arrastando.set(false);
	}

	onWheel(event: WheelEvent): void {
		event.preventDefault();
		const delta = event.deltaY < 0 ? 1 : -1;
		const proximoZoom = Math.max(
			MIN_ZOOM,
			Math.min(MAX_ZOOM, this.zoom() + delta)
		);
		if (proximoZoom !== this.zoom()) {
			this.zoomChange.emit(proximoZoom);
		}
	}

	onMarkerClick(event: MouseEvent, planta: PlantaBiogasComLocalizacao): void {
		event.stopPropagation();
		if (this.dragMoved) {
			return;
		}
		this.plantaClick.emit(planta);
	}

	obterLinkGoogleMaps(planta: PlantaBiogasComLocalizacao): string {
		const query = encodeURIComponent(`${planta.latitude},${planta.longitude}`);
		return `https://www.google.com/maps/search/?api=1&query=${query}`;
	}

	private atualizarDimensoes(): void {
		const el = this.containerRef()?.nativeElement;
		if (!el) {
			return;
		}
		const rect = el.getBoundingClientRect();
		const width = rect.width > 0 ? Math.round(rect.width) : DEFAULT_WIDTH;
		const height = rect.height > 0 ? Math.round(rect.height) : DEFAULT_HEIGHT;

		if (width !== this.viewportWidth() || height !== this.viewportHeight()) {
			this.viewportWidth.set(width);
			this.viewportHeight.set(height);
			this.viewportChange.emit({ width, height });
		}
	}
}
