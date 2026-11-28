import {
	EstadoBrasilInfo,
	PlantaBiogasComLocalizacao,
	PlantaBiogasDTO,
	RegiaoBrasil,
	RegiaoBrasilInfo,
	SiglaEstadoBrasil
} from '../models/mapa-biogas.model';

export const REGIOES_BRASIL: readonly RegiaoBrasilInfo[] = [
	{
		id: 'Norte',
		nome: 'Norte',
		centro: { lat: -3.4653, lng: -62.2159 },
		zoom: 5
	},
	{
		id: 'Nordeste',
		nome: 'Nordeste',
		centro: { lat: -9.6498, lng: -40.7089 },
		zoom: 5
	},
	{
		id: 'Centro-Oeste',
		nome: 'Centro-Oeste',
		centro: { lat: -15.7801, lng: -53.0978 },
		zoom: 5
	},
	{
		id: 'Sudeste',
		nome: 'Sudeste',
		centro: { lat: -20.3155, lng: -45.4194 },
		zoom: 6
	},
	{
		id: 'Sul',
		nome: 'Sul',
		centro: { lat: -27.2423, lng: -51.4046 },
		zoom: 6
	}
];

export const ESTADOS_BRASIL: readonly EstadoBrasilInfo[] = [
	{
		uf: 'AC',
		nome: 'Acre',
		regiao: 'Norte',
		centro: { lat: -9.0238, lng: -70.812 },
		zoom: 7,
		bounds: { minLat: -11.15, maxLat: -7.11, minLng: -74.0, maxLng: -66.62 }
	},
	{
		uf: 'AL',
		nome: 'Alagoas',
		regiao: 'Nordeste',
		centro: { lat: -9.5713, lng: -36.782 },
		zoom: 8,
		bounds: { minLat: -10.5, maxLat: -8.81, minLng: -38.24, maxLng: -35.15 }
	},
	{
		uf: 'AP',
		nome: 'Amapá',
		regiao: 'Norte',
		centro: { lat: 1.4102, lng: -51.77 },
		zoom: 7,
		bounds: { minLat: -1.24, maxLat: 4.44, minLng: -54.88, maxLng: -49.87 }
	},
	{
		uf: 'AM',
		nome: 'Amazonas',
		regiao: 'Norte',
		centro: { lat: -3.4168, lng: -65.8561 },
		zoom: 6,
		bounds: { minLat: -9.82, maxLat: 2.25, minLng: -73.8, maxLng: -56.1 }
	},
	{
		uf: 'BA',
		nome: 'Bahia',
		regiao: 'Nordeste',
		centro: { lat: -12.5797, lng: -41.7007 },
		zoom: 6,
		bounds: { minLat: -18.35, maxLat: -8.53, minLng: -46.62, maxLng: -37.34 }
	},
	{
		uf: 'CE',
		nome: 'Ceará',
		regiao: 'Nordeste',
		centro: { lat: -5.4984, lng: -39.3206 },
		zoom: 7,
		bounds: { minLat: -7.86, maxLat: -2.78, minLng: -41.42, maxLng: -37.25 }
	},
	{
		uf: 'DF',
		nome: 'Distrito Federal',
		regiao: 'Centro-Oeste',
		centro: { lat: -15.7998, lng: -47.8645 },
		zoom: 10,
		bounds: { minLat: -16.06, maxLat: -15.5, minLng: -48.29, maxLng: -47.3 }
	},
	{
		uf: 'ES',
		nome: 'Espírito Santo',
		regiao: 'Sudeste',
		centro: { lat: -19.1834, lng: -40.3089 },
		zoom: 8,
		bounds: { minLat: -21.3, maxLat: -17.89, minLng: -41.88, maxLng: -39.68 }
	},
	{
		uf: 'GO',
		nome: 'Goiás',
		regiao: 'Centro-Oeste',
		centro: { lat: -15.827, lng: -49.8362 },
		zoom: 7,
		bounds: { minLat: -19.5, maxLat: -12.39, minLng: -53.25, maxLng: -45.9 }
	},
	{
		uf: 'MA',
		nome: 'Maranhão',
		regiao: 'Nordeste',
		centro: { lat: -4.9609, lng: -45.2744 },
		zoom: 6,
		bounds: { minLat: -10.26, maxLat: -1.04, minLng: -48.76, maxLng: -41.79 }
	},
	{
		uf: 'MT',
		nome: 'Mato Grosso',
		regiao: 'Centro-Oeste',
		centro: { lat: -12.6819, lng: -56.9211 },
		zoom: 6,
		bounds: { minLat: -18.04, maxLat: -7.35, minLng: -61.63, maxLng: -50.22 }
	},
	{
		uf: 'MS',
		nome: 'Mato Grosso do Sul',
		regiao: 'Centro-Oeste',
		centro: { lat: -20.7722, lng: -54.7852 },
		zoom: 7,
		bounds: { minLat: -24.07, maxLat: -17.16, minLng: -58.17, maxLng: -50.92 }
	},
	{
		uf: 'MG',
		nome: 'Minas Gerais',
		regiao: 'Sudeste',
		centro: { lat: -18.5122, lng: -44.555 },
		zoom: 6,
		bounds: { minLat: -22.92, maxLat: -14.23, minLng: -51.05, maxLng: -39.86 }
	},
	{
		uf: 'PA',
		nome: 'Pará',
		regiao: 'Norte',
		centro: { lat: -3.797, lng: -52.48 },
		zoom: 6,
		bounds: { minLat: -9.84, maxLat: 2.59, minLng: -58.9, maxLng: -46.06 }
	},
	{
		uf: 'PB',
		nome: 'Paraíba',
		regiao: 'Nordeste',
		centro: { lat: -7.24, lng: -36.782 },
		zoom: 8,
		bounds: { minLat: -8.3, maxLat: -6.02, minLng: -38.77, maxLng: -34.79 }
	},
	{
		uf: 'PR',
		nome: 'Paraná',
		regiao: 'Sul',
		centro: { lat: -24.89, lng: -51.55 },
		zoom: 7,
		bounds: { minLat: -26.72, maxLat: -22.52, minLng: -54.62, maxLng: -48.02 }
	},
	{
		uf: 'PE',
		nome: 'Pernambuco',
		regiao: 'Nordeste',
		centro: { lat: -8.8137, lng: -36.9541 },
		zoom: 7,
		bounds: { minLat: -9.49, maxLat: -7.15, minLng: -41.36, maxLng: -34.81 }
	},
	{
		uf: 'PI',
		nome: 'Piauí',
		regiao: 'Nordeste',
		centro: { lat: -7.7183, lng: -42.7289 },
		zoom: 7,
		bounds: { minLat: -10.93, maxLat: -2.74, minLng: -45.99, maxLng: -40.37 }
	},
	{
		uf: 'RJ',
		nome: 'Rio de Janeiro',
		regiao: 'Sudeste',
		centro: { lat: -22.25, lng: -42.66 },
		zoom: 8,
		bounds: { minLat: -23.37, maxLat: -20.76, minLng: -44.89, maxLng: -40.96 }
	},
	{
		uf: 'RN',
		nome: 'Rio Grande do Norte',
		regiao: 'Nordeste',
		centro: { lat: -5.4026, lng: -36.9541 },
		zoom: 8,
		bounds: { minLat: -6.98, maxLat: -4.83, minLng: -38.58, maxLng: -34.97 }
	},
	{
		uf: 'RS',
		nome: 'Rio Grande do Sul',
		regiao: 'Sul',
		centro: { lat: -30.0346, lng: -53.2177 },
		zoom: 7,
		bounds: { minLat: -33.75, maxLat: -27.08, minLng: -57.65, maxLng: -49.69 }
	},
	{
		uf: 'RO',
		nome: 'Rondônia',
		regiao: 'Norte',
		centro: { lat: -10.83, lng: -63.34 },
		zoom: 7,
		bounds: { minLat: -13.69, maxLat: -7.97, minLng: -66.81, maxLng: -59.77 }
	},
	{
		uf: 'RR',
		nome: 'Roraima',
		regiao: 'Norte',
		centro: { lat: 2.7376, lng: -62.0751 },
		zoom: 7,
		bounds: { minLat: -1.58, maxLat: 5.27, minLng: -64.82, maxLng: -58.88 }
	},
	{
		uf: 'SC',
		nome: 'Santa Catarina',
		regiao: 'Sul',
		centro: { lat: -27.2423, lng: -50.2189 },
		zoom: 7,
		bounds: { minLat: -29.36, maxLat: -25.95, minLng: -53.84, maxLng: -48.32 }
	},
	{
		uf: 'SP',
		nome: 'São Paulo',
		regiao: 'Sudeste',
		centro: { lat: -22.25, lng: -48.6 },
		zoom: 7,
		bounds: { minLat: -25.31, maxLat: -19.78, minLng: -53.11, maxLng: -44.16 }
	},
	{
		uf: 'SE',
		nome: 'Sergipe',
		regiao: 'Nordeste',
		centro: { lat: -10.5741, lng: -37.3857 },
		zoom: 8,
		bounds: { minLat: -11.57, maxLat: -9.51, minLng: -38.25, maxLng: -36.39 }
	},
	{
		uf: 'TO',
		nome: 'Tocantins',
		regiao: 'Norte',
		centro: { lat: -10.1753, lng: -48.2982 },
		zoom: 7,
		bounds: { minLat: -13.47, maxLat: -5.17, minLng: -50.74, maxLng: -45.7 }
	}
];

const ESTADOS_POR_UF = new Map<SiglaEstadoBrasil, EstadoBrasilInfo>(
	ESTADOS_BRASIL.map((estado) => [estado.uf, estado])
);

const REGIOES_POR_ID = new Map<RegiaoBrasil, RegiaoBrasilInfo>(
	REGIOES_BRASIL.map((regiao) => [regiao.id, regiao])
);

export function obterEstadoPorUf(
	uf: string | null | undefined
): EstadoBrasilInfo | undefined {
	if (!uf) {
		return undefined;
	}
	return ESTADOS_POR_UF.get(uf.trim().toUpperCase() as SiglaEstadoBrasil);
}

export function obterRegiaoPorId(
	regiao: RegiaoBrasil | null | undefined
): RegiaoBrasilInfo | undefined {
	if (!regiao) {
		return undefined;
	}
	return REGIOES_POR_ID.get(regiao);
}

export function listarEstadosPorRegiao(
	regiao: RegiaoBrasil | ''
): readonly EstadoBrasilInfo[] {
	if (!regiao) {
		return ESTADOS_BRASIL;
	}
	return ESTADOS_BRASIL.filter((estado) => estado.regiao === regiao);
}

export function extrairUfDoCodigo(
	codigo: string | null | undefined
): SiglaEstadoBrasil | undefined {
	if (!codigo) {
		return undefined;
	}

	const tokens = codigo.toUpperCase().split(/[^A-Z0-9]+/).filter(Boolean);

	for (const token of tokens) {
		if (token.length === 2 && ESTADOS_POR_UF.has(token as SiglaEstadoBrasil)) {
			return token as SiglaEstadoBrasil;
		}
	}

	return undefined;
}

export function resolverEstadoPorCoordenadas(
	latitude: number,
	longitude: number
): EstadoBrasilInfo {
	const candidatosNoBoundingBox = ESTADOS_BRASIL.filter(
		({ bounds }) =>
			latitude >= bounds.minLat &&
			latitude <= bounds.maxLat &&
			longitude >= bounds.minLng &&
			longitude <= bounds.maxLng
	);

	const pool =
		candidatosNoBoundingBox.length > 0
			? candidatosNoBoundingBox
			: ESTADOS_BRASIL;

	const cosLat = Math.cos((latitude * Math.PI) / 180);

	let melhor = pool[0];
	let menorDistancia = Number.POSITIVE_INFINITY;

	for (const estado of pool) {
		const dLat = latitude - estado.centro.lat;
		const dLng = (longitude - estado.centro.lng) * cosLat;
		const dist2 = dLat * dLat + dLng * dLng;

		if (dist2 < menorDistancia) {
			menorDistancia = dist2;
			melhor = estado;
		}
	}

	return melhor;
}

export function resolverLocalizacaoPlanta(
	planta: PlantaBiogasDTO
): PlantaBiogasComLocalizacao {
	const ufPeloCodigo = extrairUfDoCodigo(planta.codigo);
	const estadoInfo =
		(ufPeloCodigo ? ESTADOS_POR_UF.get(ufPeloCodigo) : undefined) ??
		resolverEstadoPorCoordenadas(planta.latitude, planta.longitude);

	return {
		...planta,
		estado: estadoInfo.uf,
		estadoNome: estadoInfo.nome,
		regiao: estadoInfo.regiao
	};
}

export function enriquecerPlantas(
	plantas: readonly PlantaBiogasDTO[]
): PlantaBiogasComLocalizacao[] {
	return plantas.map((planta) => resolverLocalizacaoPlanta(planta));
}
