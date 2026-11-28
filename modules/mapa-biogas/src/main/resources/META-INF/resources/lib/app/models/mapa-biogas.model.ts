export type TipoMapaGoogle = 'roadmap' | 'satellite' | 'hybrid' | 'terrain';

export type RegiaoBrasil =
	| 'Norte'
	| 'Nordeste'
	| 'Centro-Oeste'
	| 'Sudeste'
	| 'Sul';

export type SiglaEstadoBrasil =
	| 'AC'
	| 'AL'
	| 'AP'
	| 'AM'
	| 'BA'
	| 'CE'
	| 'DF'
	| 'ES'
	| 'GO'
	| 'MA'
	| 'MT'
	| 'MS'
	| 'MG'
	| 'PA'
	| 'PB'
	| 'PR'
	| 'PE'
	| 'PI'
	| 'RJ'
	| 'RN'
	| 'RS'
	| 'RO'
	| 'RR'
	| 'SC'
	| 'SP'
	| 'SE'
	| 'TO';

export interface CoordenadasGeograficas {
	lat: number;
	lng: number;
}

export interface PlantaBiogasDTO {
	id: number;
	nome: string;
	latitude: number;
	longitude: number;
	codigo: string;
}

export interface PlantaBiogasComLocalizacao extends PlantaBiogasDTO {
	estado: SiglaEstadoBrasil;
	estadoNome: string;
	regiao: RegiaoBrasil;
}

export interface ListarPlantasResponseDTO {
	success: boolean;
	total: number;
	plantas: PlantaBiogasDTO[];
	message?: string;
}

export interface RegiaoBrasilInfo {
	id: RegiaoBrasil;
	nome: string;
	centro: CoordenadasGeograficas;
	zoom: number;
}

export interface EstadoBrasilBounds {
	minLat: number;
	maxLat: number;
	minLng: number;
	maxLng: number;
}

export interface EstadoBrasilInfo {
	uf: SiglaEstadoBrasil;
	nome: string;
	regiao: RegiaoBrasil;
	centro: CoordenadasGeograficas;
	zoom: number;
	bounds: EstadoBrasilBounds;
}

export interface PortletConfig {
	portletNamespace: string;
	listarPlantasUrl: string;
	googleMapsApiKey: string;
	defaultLat: number;
	defaultLng: number;
	defaultZoom: number;
}

export const BRASIL_CENTRO_PADRAO: CoordenadasGeograficas = {
	lat: -14.235,
	lng: -51.9253
};

export const BRASIL_ZOOM_PADRAO = 4;

export interface OpcaoTipoMapa {
	id: TipoMapaGoogle;
	label: string;
	embedCode: 'm' | 'k' | 'h' | 'p';
}

export const OPCOES_TIPO_MAPA: readonly OpcaoTipoMapa[] = [
	{ id: 'roadmap', label: 'Mapa', embedCode: 'm' },
	{ id: 'satellite', label: 'Satélite', embedCode: 'k' },
	{ id: 'hybrid', label: 'Híbrido', embedCode: 'h' },
	{ id: 'terrain', label: 'Relevo', embedCode: 'p' }
];
