import { CoordenadasGeograficas, TipoMapaGoogle } from '../models/mapa-biogas.model';

export const TILE_SIZE = 256;
export const MAX_MERCATOR_LAT = 85.05112878;

export interface PontoPixel {
	x: number;
	y: number;
}

export interface TileMapa {
	key: string;
	x: number;
	y: number;
	z: number;
	left: number;
	top: number;
	primaryUrl: string;
	fallbackUrl: string;
}

export interface EnquadramentoMapa {
	centro: CoordenadasGeograficas;
	zoom: number;
}

const GOOGLE_TILE_LYRS: Record<TipoMapaGoogle, string> = {
	roadmap: 'm',
	satellite: 's',
	hybrid: 'y',
	terrain: 'p'
};

export function clampLatitude(lat: number): number {
	return Math.max(-MAX_MERCATOR_LAT, Math.min(MAX_MERCATOR_LAT, lat));
}

export function normalizeLongitude(lng: number): number {
	let normalized = ((lng + 180) % 360 + 360) % 360 - 180;
	if (normalized === -180 && lng > 0) {
		normalized = 180;
	}
	return normalized;
}

/**
 * Converte latitude/longitude para coordenadas de pixel no mundo Web Mercator (EPSG:3857)
 * para um dado nível de zoom.
 */
export function latLngToWorldPixel(
	lat: number,
	lng: number,
	zoom: number
): PontoPixel {
	const clampedLat = clampLatitude(lat);
	const worldSize = TILE_SIZE * Math.pow(2, zoom);
	const sinLat = Math.sin((clampedLat * Math.PI) / 180);

	const x = ((lng + 180) / 360) * worldSize;
	const y =
		(0.5 - Math.log((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * worldSize;

	return { x, y };
}

/**
 * Converte coordenadas de pixel no mundo Web Mercator de volta para latitude/longitude.
 */
export function worldPixelToLatLng(
	x: number,
	y: number,
	zoom: number
): CoordenadasGeograficas {
	const worldSize = TILE_SIZE * Math.pow(2, zoom);
	const lng = normalizeLongitude((x / worldSize) * 360 - 180);
	const n = Math.PI - (2 * Math.PI * y) / worldSize;
	const lat = clampLatitude(
		(180 / Math.PI) * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)))
	);

	return { lat, lng };
}

/**
 * Projeta uma coordenada geográfica para posição (x, y) em pixels relativa ao contêiner do mapa.
 */
export function projectLatLngToViewport(
	ponto: CoordenadasGeograficas,
	centro: CoordenadasGeograficas,
	zoom: number,
	viewportWidth: number,
	viewportHeight: number
): PontoPixel {
	const centerPixel = latLngToWorldPixel(centro.lat, centro.lng, zoom);
	const pointPixel = latLngToWorldPixel(ponto.lat, ponto.lng, zoom);

	return {
		x: pointPixel.x - centerPixel.x + viewportWidth / 2,
		y: pointPixel.y - centerPixel.y + viewportHeight / 2
	};
}

/**
 * Gera a URL do tile do Google Maps para o tipo de camada selecionado.
 */
export function buildGoogleTileUrl(
	x: number,
	y: number,
	z: number,
	tipoMapa: TipoMapaGoogle
): string {
	const server = (((x + y) % 4) + 4) % 4;
	const lyrs = GOOGLE_TILE_LYRS[tipoMapa] ?? 'm';
	return `https://mt${server}.google.com/vt/lyrs=${lyrs}&hl=pt-BR&x=${x}&y=${y}&z=${z}`;
}

/**
 * Gera a URL do tile de fallback (OpenStreetMap).
 */
export function buildOsmFallbackTileUrl(x: number, y: number, z: number): string {
	return `https://tile.openstreetmap.org/${z}/${x}/${y}.png`;
}

/**
 * Calcula todos os tiles necessários para cobrir o viewport atual (com margem de 1 tile).
 */
export function computeVisibleTiles(
	centro: CoordenadasGeograficas,
	zoom: number,
	viewportWidth: number,
	viewportHeight: number,
	tipoMapa: TipoMapaGoogle
): TileMapa[] {
	const safeWidth = Math.max(viewportWidth, TILE_SIZE);
	const safeHeight = Math.max(viewportHeight, TILE_SIZE);
	const intZoom = Math.round(zoom);
	const maxTileIndex = Math.pow(2, intZoom);
	const centerPixel = latLngToWorldPixel(centro.lat, centro.lng, intZoom);

	const minWorldX = centerPixel.x - safeWidth / 2;
	const maxWorldX = centerPixel.x + safeWidth / 2;
	const minWorldY = centerPixel.y - safeHeight / 2;
	const maxWorldY = centerPixel.y + safeHeight / 2;

	const startTileX = Math.floor(minWorldX / TILE_SIZE) - 1;
	const endTileX = Math.floor(maxWorldX / TILE_SIZE) + 1;
	const startTileY = Math.max(0, Math.floor(minWorldY / TILE_SIZE) - 1);
	const endTileY = Math.min(
		maxTileIndex - 1,
		Math.floor(maxWorldY / TILE_SIZE) + 1
	);

	const tiles: TileMapa[] = [];

	for (let ty = startTileY; ty <= endTileY; ty++) {
		for (let tx = startTileX; tx <= endTileX; tx++) {
			const wrappedX = ((tx % maxTileIndex) + maxTileIndex) % maxTileIndex;
			const left = tx * TILE_SIZE - centerPixel.x + safeWidth / 2;
			const top = ty * TILE_SIZE - centerPixel.y + safeHeight / 2;

			tiles.push({
				key: `${intZoom}-${tx}-${ty}-${tipoMapa}`,
				x: wrappedX,
				y: ty,
				z: intZoom,
				left,
				top,
				primaryUrl: buildGoogleTileUrl(wrappedX, ty, intZoom, tipoMapa),
				fallbackUrl: buildOsmFallbackTileUrl(wrappedX, ty, intZoom)
			});
		}
	}

	return tiles;
}

/**
 * Calcula o centro e o nível de zoom ideais para enquadrar uma lista de coordenadas no viewport.
 */
export function calcularEnquadramentoPontos(
	pontos: readonly CoordenadasGeograficas[],
	viewportWidth: number,
	viewportHeight: number,
	minZoom = 3,
	maxZoom = 12,
	padding = 64
): EnquadramentoMapa | null {
	if (pontos.length === 0) {
		return null;
	}

	if (pontos.length === 1) {
		return {
			centro: { lat: pontos[0].lat, lng: pontos[0].lng },
			zoom: Math.min(maxZoom, 11)
		};
	}

	const baseZoom = 0;
	let minX = Number.POSITIVE_INFINITY;
	let maxX = Number.NEGATIVE_INFINITY;
	let minY = Number.POSITIVE_INFINITY;
	let maxY = Number.NEGATIVE_INFINITY;

	for (const ponto of pontos) {
		const px = latLngToWorldPixel(ponto.lat, ponto.lng, baseZoom);
		if (px.x < minX) minX = px.x;
		if (px.x > maxX) maxX = px.x;
		if (px.y < minY) minY = px.y;
		if (px.y > maxY) maxY = px.y;
	}

	const centerX = (minX + maxX) / 2;
	const centerY = (minY + maxY) / 2;
	const centro = worldPixelToLatLng(centerX, centerY, baseZoom);

	const spanX = Math.max(maxX - minX, 0.0001);
	const spanY = Math.max(maxY - minY, 0.0001);
	const availableWidth = Math.max(viewportWidth - padding * 2, 160);
	const availableHeight = Math.max(viewportHeight - padding * 2, 160);

	const zoomX = Math.log2(availableWidth / spanX);
	const zoomY = Math.log2(availableHeight / spanY);
	const fittedZoom = Math.floor(Math.min(zoomX, zoomY));

	return {
		centro,
		zoom: Math.max(minZoom, Math.min(maxZoom, fittedZoom))
	};
}
