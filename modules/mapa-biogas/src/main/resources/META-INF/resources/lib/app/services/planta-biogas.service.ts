import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable, of } from 'rxjs';
import { PLANTAS_BIOGAS_FALLBACK } from '../data/plantas-biogas.mock';
import {
	ListarPlantasResponseDTO,
	PlantaBiogasComLocalizacao,
	PlantaBiogasDTO
} from '../models/mapa-biogas.model';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { enriquecerPlantas } from '../utils/brasil-geo.util';

declare const Liferay: { authToken?: string } | undefined;

@Injectable({
	providedIn: 'root'
})
export class PlantaBiogasService {
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	listarPlantas(): Observable<PlantaBiogasComLocalizacao[]> {
		const url = this.portletConfig.listarPlantasUrl?.trim();

		if (!url) {
			return of(enriquecerPlantas(PLANTAS_BIOGAS_FALLBACK));
		}

		let headers = new HttpHeaders({
			Accept: 'application/json'
		});

		if (typeof Liferay !== 'undefined' && Liferay?.authToken) {
			headers = headers.set('x-csrf-token', Liferay.authToken);
		}

		return this.http
			.get<ListarPlantasResponseDTO | PlantaBiogasDTO[]>(url, { headers })
			.pipe(
				map((response) => {
					const lista = Array.isArray(response)
						? response
						: response?.plantas ?? [];
					return enriquecerPlantas(lista);
				})
			);
	}
}
