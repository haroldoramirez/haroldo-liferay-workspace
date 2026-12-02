export type CamadaMapaOpenLayers =
	| 'osm'
	| 'carto-light'
	| 'satelite'
	| 'relevo';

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
	defaultLat: number;
	defaultLng: number;
	defaultZoom: number;
}

export const BRASIL_CENTRO_PADRAO: CoordenadasGeograficas = {
	lat: -14.235,
	lng: -51.9253
};

export const BRASIL_ZOOM_PADRAO = 4;

export interface OpcaoCamadaMapa {
	id: CamadaMapaOpenLayers;
	label: string;
}

export const OPCOES_CAMADA_MAPA: readonly OpcaoCamadaMapa[] = [
	{ id: 'osm', label: 'OpenStreetMap' },
	{ id: 'carto-light', label: 'CARTO Claro' },
	{ id: 'satelite', label: 'Satélite' },
	{ id: 'relevo', label: 'Relevo' }
];
