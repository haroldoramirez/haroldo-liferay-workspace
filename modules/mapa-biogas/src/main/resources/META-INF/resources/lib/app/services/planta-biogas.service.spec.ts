import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { BRASIL_CENTRO_PADRAO, BRASIL_ZOOM_PADRAO } from '../models/mapa-biogas.model';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { PlantaBiogasService } from './planta-biogas.service';

describe('PlantaBiogasService', () => {
	it('deve consultar o endpoint configurado e enriquecer os dados com estado e região', async () => {
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						portletNamespace: '_mapabiogas_',
						listarPlantasUrl: '/o/mapa/plantas',
						googleMapsApiKey: '',
						defaultLat: BRASIL_CENTRO_PADRAO.lat,
						defaultLng: BRASIL_CENTRO_PADRAO.lng,
						defaultZoom: BRASIL_ZOOM_PADRAO
					}
				}
			]
		});

		const service = TestBed.inject(PlantaBiogasService);
		const httpTesting = TestBed.inject(HttpTestingController);

		const promise = firstValueFrom(service.listarPlantas());
		const req = httpTesting.expectOne('/o/mapa/plantas');

		expect(req.request.method).toBe('GET');
		req.flush({
			success: true,
			total: 2,
			plantas: [
				{
					id: 1,
					nome: 'Usina Biogás Itaipu',
					latitude: -25.4081,
					longitude: -54.5889,
					codigo: 'BIO-PR-001'
				},
				{
					id: 2,
					nome: 'Planta Manaus',
					latitude: -3.119,
					longitude: -60.0217,
					codigo: '0002'
				}
			]
		});

		const result = await promise;
		expect(result).toHaveLength(2);
		expect(result[0].estado).toBe('PR');
		expect(result[0].regiao).toBe('Sul');
		expect(result[1].estado).toBe('AM');
		expect(result[1].regiao).toBe('Norte');

		httpTesting.verify();
	});

	it('deve retornar o dataset local de fallback quando listarPlantasUrl não estiver configurada', async () => {
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						portletNamespace: '_mapabiogas_',
						listarPlantasUrl: '',
						googleMapsApiKey: '',
						defaultLat: BRASIL_CENTRO_PADRAO.lat,
						defaultLng: BRASIL_CENTRO_PADRAO.lng,
						defaultZoom: BRASIL_ZOOM_PADRAO
					}
				}
			]
		});

		const service = TestBed.inject(PlantaBiogasService);
		const result = await firstValueFrom(service.listarPlantas());

		expect(result.length).toBeGreaterThanOrEqual(10);
		expect(result.every((p) => Boolean(p.estado && p.regiao))).toBe(true);
	});
});
