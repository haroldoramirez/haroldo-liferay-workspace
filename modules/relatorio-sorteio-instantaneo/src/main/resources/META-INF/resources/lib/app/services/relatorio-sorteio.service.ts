import { HttpClient, HttpHeaders, HttpResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import {
	ExportarGanhadoresDTO,
	RelatorioSorteioConsultaDTO,
	RelatorioSorteioResponseDTO,
	RelatorioSorteioResultado
} from '../models/relatorio-sorteio.dto';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';

declare const Liferay: { authToken?: string } | undefined;

@Injectable({
	providedIn: 'root'
})
export class RelatorioSorteioService {
	private readonly http = inject(HttpClient);
	private readonly portletConfig = inject(PORTLET_CONFIG);

	private readonly _resultadoConsulta =
		signal<RelatorioSorteioResultado | null>(null);
	readonly resultadoConsulta = this._resultadoConsulta.asReadonly();

	consultarRelatorio(
		dto: RelatorioSorteioConsultaDTO
	): Observable<RelatorioSorteioResponseDTO> {
		const url = this.portletConfig.consultarRelatorioUrl;

		if (!url) {
			return throwError(
				() =>
					new Error(
						'URL do ResourceCommand de consulta não configurada no portlet.'
					)
			);
		}

		const headers = this.buildJsonHeaders('application/json');

		return this.http.post<RelatorioSorteioResponseDTO>(url, dto, {
			headers
		});
	}

	exportarGanhadoresXlsx(
		dto: ExportarGanhadoresDTO
	): Observable<HttpResponse<Blob>> {
		const url = this.portletConfig.exportarGanhadoresUrl;

		if (!url) {
			return throwError(
				() =>
					new Error(
						'URL do ResourceCommand de exportação não configurada no portlet.'
					)
			);
		}

		const headers = this.buildJsonHeaders(
			'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
		);

		return this.http.post(url, dto, {
			headers,
			observe: 'response',
			responseType: 'blob'
		});
	}

	definirResultadoConsulta(resultado: RelatorioSorteioResultado): void {
		this._resultadoConsulta.set(resultado);
	}

	limparResultadoConsulta(): void {
		this._resultadoConsulta.set(null);
	}

	private buildJsonHeaders(accept: string): HttpHeaders {
		let headers = new HttpHeaders({
			'Content-Type': 'application/json',
			Accept: accept
		});

		if (typeof Liferay !== 'undefined' && Liferay?.authToken) {
			headers = headers.set('x-csrf-token', Liferay.authToken);
		}

		return headers;
	}
}
