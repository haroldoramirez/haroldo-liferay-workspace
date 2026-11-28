import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import {
	IdentificadorArquivoDTO,
	IdentificadorArquivoResponseDTO,
	ValidacaoDocumentoResponseDTO
} from '../models/autenticidade.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';

declare const Liferay: { authToken?: string } | undefined;

@Injectable({
	providedIn: 'root'
})
export class AutenticidadeDocumentoService {
	
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	validarDocumento(arquivo: File, turnstileToken: string): Observable<ValidacaoDocumentoResponseDTO> {
		
		const url = this.portletConfig.validarDocumentoUrl;

		if (!url) {
			return throwError(
				() =>
					new Error(
						'URL do ResourceCommand de validação de documento não configurada no portlet.'
					)
			);
		}

		const formData = new FormData();
		
		formData.append('arquivo', arquivo, arquivo.name);
		formData.append('turnstileToken', turnstileToken);

		let headers = new HttpHeaders({
			Accept: 'application/json'
		});

		if (typeof Liferay !== 'undefined' && Liferay?.authToken) {
			headers = headers.set('x-csrf-token', Liferay.authToken);
		}

		return this.http.post<ValidacaoDocumentoResponseDTO>(url, formData, {
			headers
		});
		
	}

	consultarIdentificador(dto: IdentificadorArquivoDTO): Observable<IdentificadorArquivoResponseDTO> {
		
		const url = this.portletConfig.consultarIdentificadorUrl;

		if (!url) {
			return throwError(
				() =>
					new Error(
						'URL do ResourceCommand de identificador do arquivo não configurada no portlet.'
					)
			);
		}

		let headers = new HttpHeaders({
			'Content-Type': 'application/json',
			Accept: 'application/json'
		});

		if (typeof Liferay !== 'undefined' && Liferay?.authToken) {
			headers = headers.set('x-csrf-token', Liferay.authToken);
		}

		return this.http.post<IdentificadorArquivoResponseDTO>(url, dto, {
			headers
		});
	}
	
}