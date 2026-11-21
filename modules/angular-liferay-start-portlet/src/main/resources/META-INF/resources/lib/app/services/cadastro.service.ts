import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { CadastroDTO, CadastroResponseDTO } from '../models/cadastro.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';

declare const Liferay: { authToken?: string } | undefined;

@Injectable({
	providedIn: 'root'
})
export class CadastroService {
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	enviarCadastro(dto: CadastroDTO): Observable<CadastroResponseDTO> {
		const url = this.portletConfig.salvarCadastroUrl;

		if (!url) {
			return throwError(
				() => new Error('URL do ResourceCommand não configurada no portlet.')
			);
		}

		let headers = new HttpHeaders({
			'Content-Type': 'application/json',
			Accept: 'application/json'
		});

		if (typeof Liferay !== 'undefined' && Liferay?.authToken) {
			headers = headers.set('x-csrf-token', Liferay.authToken);
		}

		return this.http.post<CadastroResponseDTO>(url, dto, { headers });
	}
}
