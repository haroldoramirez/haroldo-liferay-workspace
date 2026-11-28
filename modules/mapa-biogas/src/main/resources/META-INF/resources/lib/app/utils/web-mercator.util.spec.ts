import {
	buildGoogleTileUrl,
	calcularEnquadramentoPontos,
	computeVisibleTiles,
	latLngToWorldPixel,
	projectLatLngToViewport,
	worldPixelToLatLng
} from './web-mercator.util';

describe('web-mercator.util', () => {
	it('deve converter lat/lng para pixel e retornar às mesmas coordenadas', () => {
		const original = { lat: -14.235, lng: -51.9253 };
		const pixel = latLngToWorldPixel(original.lat, original.lng, 6);
		const restored = worldPixelToLatLng(pixel.x, pixel.y, 6);

		expect(restored.lat).toBeCloseTo(original.lat, 4);
		expect(restored.lng).toBeCloseTo(original.lng, 4);
	});

	it('deve projetar o centro do mapa exatamente no meio do viewport', () => {
		const centro = { lat: -14.235, lng: -51.9253 };
		const pos = projectLatLngToViewport(centro, centro, 4, 800, 600);

		expect(pos.x).toBeCloseTo(400, 2);
		expect(pos.y).toBeCloseTo(300, 2);
	});

	it('deve gerar URLs de tiles do Google Maps conforme a camada selecionada', () => {
		expect(buildGoogleTileUrl(5, 8, 4, 'roadmap')).toContain('lyrs=m');
		expect(buildGoogleTileUrl(5, 8, 4, 'satellite')).toContain('lyrs=s');
		expect(buildGoogleTileUrl(5, 8, 4, 'hybrid')).toContain('lyrs=y');
		expect(buildGoogleTileUrl(5, 8, 4, 'terrain')).toContain('lyrs=p');
		expect(buildGoogleTileUrl(5, 8, 4, 'roadmap')).toContain('hl=pt-BR');
	});

	it('deve calcular tiles visíveis cobrindo o viewport', () => {
		const tiles = computeVisibleTiles(
			{ lat: -14.235, lng: -51.9253 },
			4,
			800,
			560,
			'roadmap'
		);

		expect(tiles.length).toBeGreaterThan(0);
		expect(tiles[0].primaryUrl).toContain('google.com/vt/lyrs=m');
		expect(tiles[0].fallbackUrl).toContain('tile.openstreetmap.org');
	});

	it('deve calcular o enquadramento ideal para múltiplos pontos de uma região', () => {
		const pontosSul = [
			{ lat: -25.4081, lng: -54.5889 },
			{ lat: -27.1004, lng: -52.6152 },
			{ lat: -29.1678, lng: -51.1794 }
		];

		const enquadramento = calcularEnquadramentoPontos(pontosSul, 860, 560);

		expect(enquadramento).not.toBeNull();
		expect(enquadramento!.zoom).toBeGreaterThanOrEqual(5);
		expect(enquadramento!.centro.lat).toBeLessThan(-24);
		expect(enquadramento!.centro.lat).toBeGreaterThan(-30);
	});
});
