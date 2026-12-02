import {
	Component,
	OnDestroy,
	OnInit,
	computed,
	inject,
	signal
} from '@angular/core';
import { Subscription } from 'rxjs';
import {
	CamadaMapaOpenLayers,
	CoordenadasGeograficas,
	OPCOES_CAMADA_MAPA,
	PlantaBiogasComLocalizacao,
	RegiaoBrasil,
	SiglaEstadoBrasil
} from '../../models/mapa-biogas.model';
import { PlantaBiogasService } from '../../services/planta-biogas.service';
import { PORTLET_CONFIG } from '../../tokens/portlet-config.token';
import {
	REGIOES_BRASIL,
	listarEstadosPorRegiao,
	obterEstadoPorUf,
	obterRegiaoPorId
} from '../../utils/brasil-geo.util';
import { MapaOpenlayersComponent } from '../mapa-openlayers/mapa-openlayers.component';

const MIN_ZOOM = 3;
const MAX_ZOOM = 18;
const PLANTA_FOCO_ZOOM = 12;

@Component({
	selector: 'app-mapa-biogas-page',
	standalone: true,
	imports: [MapaOpenlayersComponent],
	templateUrl: './mapa-biogas.component.html',
	styleUrl: './mapa-biogas.component.css'
})
export class MapaBiogasComponent implements OnInit, OnDestroy {
	private readonly config = inject(PORTLET_CONFIG);
	private readonly plantaService = inject(PlantaBiogasService);

	readonly opcoesCamada = OPCOES_CAMADA_MAPA;
	readonly regioes = REGIOES_BRASIL;

	readonly camadaAtiva = signal<CamadaMapaOpenLayers>('osm');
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
	readonly ajustarEnquadramentoTick = signal<number>(0);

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

	readonly camadaAtivaLabel = computed<string>(() => {
		const atual = this.opcoesCamada.find(
			(item) => item.id === this.camadaAtiva()
		);
		return atual ? atual.label : 'OpenStreetMap';
	});

	readonly coordenadasFormatadas = computed<string>(() => {
		const { lat, lng } = this.centro();
		return `${lat.toFixed(4)}°, ${lng.toFixed(4)}°`;
	});

	private plantasSubscription: Subscription | null = null;

	ngOnInit(): void {
		this.carregarPlantas();
	}

	ngOnDestroy(): void {
		this.plantasSubscription?.unsubscribe();
	}

	carregarPlantas(): void {
		this.plantasSubscription?.unsubscribe();
		this.carregandoPlantas.set(true);
		this.erroPlantas.set(null);

		this.plantasSubscription = this.plantaService.listarPlantas().subscribe({
			next: (lista) => {
				this.plantas.set(lista);
				this.carregandoPlantas.set(false);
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
		this.aplicarFocoPorFiltro();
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
		this.aplicarFocoPorFiltro();
	}

	onBuscaInput(valor: string): void {
		this.termoBusca.set(valor);
		const idAtual = this.plantaSelecionadaId();
		if (
			idAtual !== null &&
			!this.plantasFiltradas().some((planta) => planta.id === idAtual)
		) {
			this.plantaSelecionadaId.set(null);
		}
		this.aplicarFocoPorFiltro();
	}

	limparFiltros(): void {
		this.regiaoSelecionada.set('');
		this.estadoSelecionado.set('');
		this.termoBusca.set('');
		this.plantaSelecionadaId.set(null);
		this.centralizarBrasil();
	}

	selecionarPlanta(planta: PlantaBiogasComLocalizacao): void {
		this.plantaSelecionadaId.set(planta.id);
		this.centro.set({
			lat: planta.latitude,
			lng: planta.longitude
		});
		this.zoom.set(PLANTA_FOCO_ZOOM);
	}

	limparSelecaoPlanta(): void {
		this.plantaSelecionadaId.set(null);
		this.aplicarFocoPorFiltro();
	}

	onCentroMapaChange(novoCentro: CoordenadasGeograficas): void {
		this.centro.set(novoCentro);
	}

	onZoomMapaChange(novoZoom: number): void {
		this.zoom.set(Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, novoZoom)));
	}

	obterLinkExternoMapa(planta: PlantaBiogasComLocalizacao): string {
		return `https://www.openstreetmap.org/?mlat=${planta.latitude}&mlon=${planta.longitude}#map=13/${planta.latitude}/${planta.longitude}`;
	}

	selecionarCamada(camada: CamadaMapaOpenLayers): void {
		this.camadaAtiva.set(camada);
	}

	aumentarZoom(): void {
		this.zoom.set(Math.min(MAX_ZOOM, this.zoom() + 1));
	}

	diminuirZoom(): void {
		this.zoom.set(Math.max(MIN_ZOOM, this.zoom() - 1));
	}

	centralizarBrasil(): void {
		this.plantaSelecionadaId.set(null);
		this.centro.set({
			lat: this.config.defaultLat,
			lng: this.config.defaultLng
		});
		this.zoom.set(this.config.defaultZoom);
	}

	private aplicarFocoPorFiltro(): void {
		const temFiltro = Boolean(
			this.regiaoSelecionada() ||
				this.estadoSelecionado() ||
				this.termoBusca().trim()
		);

		if (!temFiltro) {
			this.centro.set({
				lat: this.config.defaultLat,
				lng: this.config.defaultLng
			});
			this.zoom.set(this.config.defaultZoom);
			return;
		}

		const filtradas = this.plantasFiltradas();
		if (filtradas.length > 0) {
			this.ajustarEnquadramentoTick.update((tick) => tick + 1);
			return;
		}

		const estado = obterEstadoPorUf(this.estadoSelecionado());
		if (estado) {
			this.centro.set({ ...estado.centro });
			this.zoom.set(estado.zoom);
			return;
		}

		const regiao = obterRegiaoPorId(
			this.regiaoSelecionada() || undefined
		);
		if (regiao) {
			this.centro.set({ ...regiao.centro });
			this.zoom.set(regiao.zoom);
		}
	}
}
