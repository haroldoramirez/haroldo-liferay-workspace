import {
	AfterViewInit,
	Component,
	ElementRef,
	OnDestroy,
	OnInit,
	computed,
	inject,
	signal,
	viewChild
} from '@angular/core';
import { Subscription } from 'rxjs';
import {
	CoordenadasGeograficas,
	OPCOES_TIPO_MAPA,
	PlantaBiogasComLocalizacao,
	RegiaoBrasil,
	SiglaEstadoBrasil,
	TipoMapaGoogle
} from '../../models/mapa-biogas.model';
import {
	GoogleInfoWindowInstance,
	GoogleMapInstance,
	GoogleMapsApi,
	GoogleMapsEventListener,
	GoogleMapsLoaderService,
	GoogleMarkerInstance
} from '../../services/google-maps-loader.service';
import { PlantaBiogasService } from '../../services/planta-biogas.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import {
	REGIOES_BRASIL,
	listarEstadosPorRegiao,
	obterEstadoPorUf,
	obterRegiaoPorId
} from '../../utils/brasil-geo.util';
import { calcularEnquadramentoPontos } from '../../utils/web-mercator.util';
import { MapaInterativoComponent } from '../mapa-interativo/mapa-interativo.component';

export type ModoRenderizacaoMapa = 'js-api' | 'interativo';

const MIN_ZOOM = 3;
const MAX_ZOOM = 18;
const PLANTA_FOCO_ZOOM = 12;

@Component({
	selector: 'app-mapa-biogas-page',
	standalone: true,
	imports: [MapaInterativoComponent],
	templateUrl: './mapa-biogas.component.html',
	styleUrl: './mapa-biogas.component.css'
})
export class MapaBiogasComponent implements OnInit, AfterViewInit, OnDestroy {
	private readonly config = inject(PORTLET_CONFIG);
	private readonly mapsLoader = inject(GoogleMapsLoaderService);
	private readonly plantaService = inject(PlantaBiogasService);

	readonly mapCanvas = viewChild<ElementRef<HTMLDivElement>>('mapCanvas');

	readonly opcoesTipoMapa = OPCOES_TIPO_MAPA;
	readonly regioes = REGIOES_BRASIL;

	readonly tipoMapa = signal<TipoMapaGoogle>('roadmap');
	readonly zoom = signal<number>(this.config.defaultZoom);
	readonly centro = signal<CoordenadasGeograficas>({
		lat: this.config.defaultLat,
		lng: this.config.defaultLng
	});

	readonly plantas = signal<PlantaBiogasComLocalizacao[]>([]);
	readonly carregandoPlantas = signal<boolean>(true);
	readonly erroPlantas = signal<string | null>(null);

	readonly regiaoSelecionada = signal<RegiaoBrasil | ''>('');
	readonly estadoSelecionado = signal<SiglaEstadoBrasil | ''>('');
	readonly termoBusca = signal<string>('');
	readonly plantaSelecionadaId = signal<number | null>(null);

	readonly modoMapa = signal<ModoRenderizacaoMapa>(
		this.possuiApiKey() ? 'js-api' : 'interativo'
	);
	readonly carregandoMapa = signal<boolean>(this.possuiApiKey());
	readonly avisoFallback = signal<string | null>(null);

	private viewportSize = { width: 860, height: 560 };

	readonly estadosDisponiveis = computed(() =>
		listarEstadosPorRegiao(this.regiaoSelecionada())
	);

	readonly contagemPorRegiao = computed(() => {
		const mapa = new Map<RegiaoBrasil, number>();
		for (const planta of this.plantas()) {
			mapa.set(planta.regiao, (mapa.get(planta.regiao) ?? 0) + 1);
		}
		return mapa;
	});

	readonly contagemPorEstado = computed(() => {
		const mapa = new Map<SiglaEstadoBrasil, number>();
		const regiao = this.regiaoSelecionada();
		for (const planta of this.plantas()) {
			if (regiao && planta.regiao !== regiao) {
				continue;
			}
			mapa.set(planta.estado, (mapa.get(planta.estado) ?? 0) + 1);
		}
		return mapa;
	});

	readonly plantasFiltradas = computed<PlantaBiogasComLocalizacao[]>(() => {
		const regiao = this.regiaoSelecionada();
		const estado = this.estadoSelecionado();
		const termo = this.termoBusca().trim().toLowerCase();

		return this.plantas().filter((planta) => {
			if (regiao && planta.regiao !== regiao) {
				return false;
			}
			if (estado && planta.estado !== estado) {
				return false;
			}
			if (termo) {
				const nomeMatch = planta.nome.toLowerCase().includes(termo);
				const codigoMatch = planta.codigo.toLowerCase().includes(termo);
				const estadoMatch =
					planta.estado.toLowerCase().includes(termo) ||
					planta.estadoNome.toLowerCase().includes(termo);
				if (!nomeMatch && !codigoMatch && !estadoMatch) {
					return false;
				}
			}
			return true;
		});
	});

	readonly plantaSelecionada = computed<PlantaBiogasComLocalizacao | null>(
		() => {
			const id = this.plantaSelecionadaId();
			if (id === null) {
				return null;
			}
			return (
				this.plantasFiltradas().find((planta) => planta.id === id) ?? null
			);
		}
	);

	readonly possuiFiltrosAtivos = computed<boolean>(
		() =>
			Boolean(
				this.regiaoSelecionada() ||
					this.estadoSelecionado() ||
					this.termoBusca().trim() ||
					this.plantaSelecionadaId() !== null
			)
	);

	readonly contextoLocalizacaoLabel = computed<string>(() => {
		const selecionada = this.plantaSelecionada();
		if (selecionada) {
			return `${selecionada.nome} (${selecionada.estado})`;
		}
		const estado = obterEstadoPorUf(this.estadoSelecionado());
		if (estado) {
			return `${estado.nome} (${estado.uf})`;
		}
		const regiao = obterRegiaoPorId(
			this.regiaoSelecionada() || undefined
		);
		if (regiao) {
			return `Região ${regiao.nome}`;
		}
		return 'Brasil';
	});

	readonly tipoMapaLabel = computed<string>(() => {
		const atual = this.opcoesTipoMapa.find(
			(item) => item.id === this.tipoMapa()
		);
		return atual ? atual.label : 'Mapa';
	});

	readonly coordenadasFormatadas = computed<string>(() => {
		const { lat, lng } = this.centro();
		return `${lat.toFixed(4)}°, ${lng.toFixed(4)}°`;
	});

	private mapsApi: GoogleMapsApi | null = null;
	private mapInstance: GoogleMapInstance | null = null;
	private infoWindow: GoogleInfoWindowInstance | null = null;
	private mapListeners: GoogleMapsEventListener[] = [];
	private markerEntries = new Map<
		number,
		{ marker: GoogleMarkerInstance; listener: GoogleMapsEventListener }
	>();
	private plantasSubscription: Subscription | null = null;
	private destroyed = false;

	ngOnInit(): void {
		this.carregarPlantas();
	}

	ngAfterViewInit(): void {
		if (this.possuiApiKey()) {
			void this.inicializarGoogleMapsJsApi();
		}
	}

	ngOnDestroy(): void {
		this.destroyed = true;
		this.plantasSubscription?.unsubscribe();
		this.limparMarcadores();
		this.limparListeners();
		this.infoWindow?.close();
		this.infoWindow = null;
		this.mapInstance = null;
		this.mapsApi = null;
	}

	carregarPlantas(): void {
		this.plantasSubscription?.unsubscribe();
		this.carregandoPlantas.set(true);
		this.erroPlantas.set(null);

		this.plantasSubscription = this.plantaService.listarPlantas().subscribe({
			next: (lista) => {
				this.plantas.set(lista);
				this.carregandoPlantas.set(false);
				this.sincronizarMarcadores(false);
			},
			error: () => {
				this.erroPlantas.set(
					'Não foi possível carregar as plantas de biogás. Tente novamente.'
				);
				this.carregandoPlantas.set(false);
			}
		});
	}

	onRegiaoChange(valor: string): void {
		const regiao = (valor as RegiaoBrasil) || '';
		this.regiaoSelecionada.set(regiao);

		const estadoAtual = obterEstadoPorUf(this.estadoSelecionado());
		if (regiao && estadoAtual && estadoAtual.regiao !== regiao) {
			this.estadoSelecionado.set('');
		}

		this.plantaSelecionadaId.set(null);
		this.infoWindow?.close();
		this.enquadrarPorFiltroOuMarcadores();
		this.sincronizarMarcadores(true);
	}

	onEstadoChange(valor: string): void {
		const uf = (valor as SiglaEstadoBrasil) || '';
		this.estadoSelecionado.set(uf);

		if (uf) {
			const estadoInfo = obterEstadoPorUf(uf);
			if (estadoInfo && this.regiaoSelecionada() !== estadoInfo.regiao) {
				this.regiaoSelecionada.set(estadoInfo.regiao);
			}
		}

		this.plantaSelecionadaId.set(null);
		this.infoWindow?.close();
		this.enquadrarPorFiltroOuMarcadores();
		this.sincronizarMarcadores(true);
	}

	onBuscaInput(valor: string): void {
		this.termoBusca.set(valor);
		const idAtual = this.plantaSelecionadaId();
		if (
			idAtual !== null &&
			!this.plantasFiltradas().some((planta) => planta.id === idAtual)
		) {
			this.plantaSelecionadaId.set(null);
			this.infoWindow?.close();
		}
		if (valor.trim()) {
			this.enquadrarPorFiltroOuMarcadores();
		} else {
			this.enquadrarPorFiltroOuMarcadores();
		}
		this.sincronizarMarcadores(true);
	}

	limparFiltros(): void {
		this.regiaoSelecionada.set('');
		this.estadoSelecionado.set('');
		this.termoBusca.set('');
		this.plantaSelecionadaId.set(null);
		this.infoWindow?.close();
		this.centralizarBrasil();
		this.sincronizarMarcadores(false);
	}

	selecionarPlanta(planta: PlantaBiogasComLocalizacao): void {
		this.plantaSelecionadaId.set(planta.id);
		const posicao: CoordenadasGeograficas = {
			lat: planta.latitude,
			lng: planta.longitude
		};

		this.centro.set(posicao);
		this.zoom.set(PLANTA_FOCO_ZOOM);

		if (this.mapInstance) {
			if (this.mapInstance.panTo) {
				this.mapInstance.panTo(posicao);
			} else {
				this.mapInstance.setCenter(posicao);
			}
			this.mapInstance.setZoom(PLANTA_FOCO_ZOOM);
			this.abrirInfoWindowPlanta(planta);
		}
	}

	limparSelecaoPlanta(): void {
		this.plantaSelecionadaId.set(null);
		this.infoWindow?.close();
		this.enquadrarPorFiltroOuMarcadores();
	}

	onCentroInterativoChange(novoCentro: CoordenadasGeograficas): void {
		this.centro.set(novoCentro);
	}

	onZoomInterativoChange(novoZoom: number): void {
		this.zoom.set(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, novoZoom)));
	}

	onViewportChange(size: { width: number; height: number }): void {
		this.viewportSize = size;
	}

	obterLinkExternoGoogleMaps(planta: PlantaBiogasComLocalizacao): string {
		const query = encodeURIComponent(`${planta.latitude},${planta.longitude}`);
		return `https://www.google.com/maps/search/?api=1&query=${query}`;
	}

	selecionarTipoMapa(tipo: TipoMapaGoogle): void {
		this.tipoMapa.set(tipo);
		if (this.mapInstance) {
			this.mapInstance.setMapTypeId(tipo);
		}
	}

	aumentarZoom(): void {
		const proximoZoom = Math.min(MAX_ZOOM, this.zoom() + 1);
		this.zoom.set(proximoZoom);
		if (this.mapInstance) {
			this.mapInstance.setZoom(proximoZoom);
		}
	}

	diminuirZoom(): void {
		const proximoZoom = Math.max(MIN_ZOOM, this.zoom() - 1);
		this.zoom.set(proximoZoom);
		if (this.mapInstance) {
			this.mapInstance.setZoom(proximoZoom);
		}
	}

	centralizarBrasil(): void {
		const centroBrasil: CoordenadasGeograficas = {
			lat: this.config.defaultLat,
			lng: this.config.defaultLng
		};

		this.plantaSelecionadaId.set(null);
		this.infoWindow?.close();
		this.centro.set(centroBrasil);
		this.zoom.set(this.config.defaultZoom);

		if (this.mapInstance) {
			this.mapInstance.setCenter(centroBrasil);
			this.mapInstance.setZoom(this.config.defaultZoom);
		}
	}

	private possuiApiKey(): boolean {
		return Boolean(this.config.googleMapsApiKey?.trim());
	}

	private enquadrarPorFiltroOuMarcadores(): void {
		const temFiltro = Boolean(
			this.regiaoSelecionada() ||
				this.estadoSelecionado() ||
				this.termoBusca().trim()
		);

		if (!temFiltro) {
			const centroBrasil: CoordenadasGeograficas = {
				lat: this.config.defaultLat,
				lng: this.config.defaultLng
			};
			this.centro.set(centroBrasil);
			this.zoom.set(this.config.defaultZoom);
			if (this.mapInstance) {
				this.mapInstance.setCenter(centroBrasil);
				this.mapInstance.setZoom(this.config.defaultZoom);
			}
			return;
		}

		const filtradas = this.plantasFiltradas();
		if (filtradas.length > 0) {
			const enquadramento = calcularEnquadramentoPontos(
				filtradas.map((p) => ({ lat: p.latitude, lng: p.longitude })),
				this.viewportSize.width,
				this.viewportSize.height,
				MIN_ZOOM,
				PLANTA_FOCO_ZOOM,
				72
			);

			if (enquadramento) {
				this.centro.set(enquadramento.centro);
				this.zoom.set(enquadramento.zoom);
				if (this.mapInstance) {
					this.mapInstance.setCenter(enquadramento.centro);
					this.mapInstance.setZoom(enquadramento.zoom);
				}
				return;
			}
		}

		const estado = obterEstadoPorUf(this.estadoSelecionado());
		if (estado) {
			this.centro.set({ ...estado.centro });
			this.zoom.set(estado.zoom);
			if (this.mapInstance) {
				this.mapInstance.setCenter(estado.centro);
				this.mapInstance.setZoom(estado.zoom);
			}
			return;
		}

		const regiao = obterRegiaoPorId(
			this.regiaoSelecionada() || undefined
		);
		if (regiao) {
			this.centro.set({ ...regiao.centro });
			this.zoom.set(regiao.zoom);
			if (this.mapInstance) {
				this.mapInstance.setCenter(regiao.centro);
				this.mapInstance.setZoom(regiao.zoom);
			}
		}
	}

	private async inicializarGoogleMapsJsApi(): Promise<void> {
		this.carregandoMapa.set(true);
		this.avisoFallback.set(null);

		try {
			const mapsApi = await this.mapsLoader.load(this.config.googleMapsApiKey);

			if (this.destroyed) {
				return;
			}

			const container = this.mapCanvas()?.nativeElement;

			if (!container) {
				this.ativarModoInterativo(
					'Contêiner do mapa indisponível. Exibindo mapa interativo com todos os marcadores.'
				);
				return;
			}

			this.mapsApi = mapsApi;
			this.mapInstance = new mapsApi.Map(container, {
				center: this.centro(),
				zoom: this.zoom(),
				mapTypeId: this.tipoMapa(),
				mapTypeControl: true,
				streetViewControl: false,
				fullscreenControl: true,
				zoomControl: true
			});

			if (mapsApi.InfoWindow) {
				this.infoWindow = new mapsApi.InfoWindow();
			}

			this.registrarListeners(this.mapInstance);
			this.modoMapa.set('js-api');
			this.carregandoMapa.set(false);
			this.sincronizarMarcadores(false);
		} catch {
			if (!this.destroyed) {
				this.ativarModoInterativo(
					'Não foi possível carregar a API JavaScript do Google Maps. Exibindo mapa interativo com todos os marcadores.'
				);
			}
		}
	}

	private sincronizarMarcadores(ajustarEnquadramento: boolean): void {
		if (!this.mapInstance || !this.mapsApi?.Marker) {
			return;
		}

		this.limparMarcadores();

		const filtradas = this.plantasFiltradas();
		const MarkerCtor = this.mapsApi.Marker;

		for (const planta of filtradas) {
			const marker = new MarkerCtor({
				position: { lat: planta.latitude, lng: planta.longitude },
				map: this.mapInstance,
				title: `${planta.nome} (${planta.codigo})`,
				label: {
					text: planta.estado,
					color: '#ffffff',
					fontSize: '11px',
					fontWeight: '700'
				}
			});

			const listener = marker.addListener('click', () => {
				this.selecionarPlanta(planta);
			});

			this.markerEntries.set(planta.id, { marker, listener });
		}

		if (
			ajustarEnquadramento &&
			filtradas.length > 1 &&
			this.mapsApi.LatLngBounds &&
			this.mapInstance.fitBounds
		) {
			const bounds = new this.mapsApi.LatLngBounds();
			for (const planta of filtradas) {
				bounds.extend({ lat: planta.latitude, lng: planta.longitude });
			}
			this.mapInstance.fitBounds(bounds, 48);
		} else if (ajustarEnquadramento && filtradas.length === 1) {
			const unica = filtradas[0];
			const pos = { lat: unica.latitude, lng: unica.longitude };
			this.centro.set(pos);
			this.zoom.set(PLANTA_FOCO_ZOOM);
			this.mapInstance.setCenter(pos);
			this.mapInstance.setZoom(PLANTA_FOCO_ZOOM);
		}
	}

	private abrirInfoWindowPlanta(planta: PlantaBiogasComLocalizacao): void {
		if (!this.infoWindow || !this.mapInstance) {
			return;
		}

		const entry = this.markerEntries.get(planta.id);
		const content = `
			<div style="font-family: inherit; max-width: 260px; line-height: 1.4;">
				<div style="font-weight: 700; color: #14532d; margin-bottom: 4px;">${this.escapeHtml(planta.nome)}</div>
				<div style="font-size: 12px; color: #374151;">
					<strong>Código:</strong> ${this.escapeHtml(planta.codigo)} &nbsp;|&nbsp; <strong>ID:</strong> ${planta.id}<br/>
					<strong>Local:</strong> ${this.escapeHtml(planta.estadoNome)} (${this.escapeHtml(planta.estado)}) — ${this.escapeHtml(planta.regiao)}<br/>
					<strong>Coord.:</strong> ${planta.latitude.toFixed(4)}°, ${planta.longitude.toFixed(4)}°
				</div>
			</div>
		`;

		this.infoWindow.setContent(content);
		this.infoWindow.open({
			anchor: entry?.marker,
			map: this.mapInstance
		});
	}

	private limparMarcadores(): void {
		for (const { marker, listener } of this.markerEntries.values()) {
			listener.remove();
			marker.setMap(null);
		}
		this.markerEntries.clear();
	}

	private registrarListeners(map: GoogleMapInstance): void {
		this.limparListeners();

		this.mapListeners.push(
			map.addListener('zoom_changed', () => {
				const currentZoom = map.getZoom();
				if (typeof currentZoom === 'number') {
					this.zoom.set(currentZoom);
				}
			}),
			map.addListener('center_changed', () => {
				const currentCenter = map.getCenter();
				if (currentCenter) {
					this.centro.set({
						lat: currentCenter.lat(),
						lng: currentCenter.lng()
					});
				}
			}),
			map.addListener('maptypeid_changed', () => {
				const currentType = map.getMapTypeId() as TipoMapaGoogle | undefined;
				if (
					currentType &&
					this.opcoesTipoMapa.some((item) => item.id === currentType)
				) {
					this.tipoMapa.set(currentType);
				}
			})
		);
	}

	private limparListeners(): void {
		for (const listener of this.mapListeners) {
			listener.remove();
		}
		this.mapListeners = [];
	}

	private ativarModoInterativo(mensagem: string): void {
		this.modoMapa.set('interativo');
		this.carregandoMapa.set(false);
		this.avisoFallback.set(mensagem);
	}

	private escapeHtml(text: string): string {
		return text
			.replace(/&/g, '&amp;')
			.replace(/</g, '&lt;')
			.replace(/>/g, '&gt;')
			.replace(/"/g, '&quot;')
			.replace(/'/g, '&#39;');
	}
}
