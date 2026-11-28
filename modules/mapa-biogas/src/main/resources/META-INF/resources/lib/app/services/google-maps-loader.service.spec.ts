import { GoogleMapsLoaderService } from './google-maps-loader.service';

describe('GoogleMapsLoaderService', () => {
	let service: GoogleMapsLoaderService;

	beforeEach(() => {
		service = new GoogleMapsLoaderService();
		delete window.google;
		document
			.querySelectorAll('script[data-google-maps-script="true"]')
			.forEach((el) => el.remove());
	});

	it('deve rejeitar quando a chave de API não for informada', async () => {
		await expect(service.load('   ')).rejects.toThrow(
			'Chave da API do Google Maps não informada.'
		);
	});

	it('deve retornar imediatamente quando window.google.maps já estiver disponível', async () => {
		const fakeApi = { Map: vi.fn() };
		window.google = { maps: fakeApi as any };

		const api = await service.load('AIzaValidKey');
		expect(api).toBe(fakeApi);
	});

	it('deve injetar a tag script do Google Maps com idioma pt-BR e região BR', async () => {
		const fakeApi = { Map: vi.fn() };
		const promise = service.load('AIzaTestKey123');

		const script = document.querySelector<HTMLScriptElement>(
			'script[data-google-maps-script="true"]'
		);

		expect(script).toBeTruthy();
		expect(script?.src).toContain('key=AIzaTestKey123');
		expect(script?.src).toContain('language=pt-BR');
		expect(script?.src).toContain('region=BR');

		window.google = { maps: fakeApi as any };
		script?.dispatchEvent(new Event('load'));

		await expect(promise).resolves.toBe(fakeApi);
	});
});
