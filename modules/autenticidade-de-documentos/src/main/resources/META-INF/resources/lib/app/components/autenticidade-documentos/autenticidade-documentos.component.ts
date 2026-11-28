import { Component, signal } from '@angular/core';
import { IdentificadorArquivoFormComponent } from '../identificador-arquivo-form/identificador-arquivo-form.component';
import { ValidacaoDocumentoFormComponent } from '../validacao-documento-form/validacao-documento-form.component';

export type AbaAutenticidade = 'validacao' | 'identificador';

@Component({
	selector: 'app-autenticidade-documentos',
	standalone: true,
	imports: [ValidacaoDocumentoFormComponent, IdentificadorArquivoFormComponent],
	templateUrl: './autenticidade-documentos.component.html',
	styleUrl: './autenticidade-documentos.component.css'
})
export class AutenticidadeDocumentosComponent {
	readonly abaAtiva = signal<AbaAutenticidade>('validacao');

	selecionarAba(aba: AbaAutenticidade): void {
		this.abaAtiva.set(aba);
	}
}