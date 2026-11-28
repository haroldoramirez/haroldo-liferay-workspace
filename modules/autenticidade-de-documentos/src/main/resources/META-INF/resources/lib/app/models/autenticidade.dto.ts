export interface ValidacaoDocumentoDTO {
	nomeArquivo: string;
	tipoConteudo: string;
	tamanhoBytes: number;
	hashSha256: string;
}

export interface ValidacaoDocumentoResponseDTO {
	success: boolean;
	message: string;
	dados?: ValidacaoDocumentoDTO;
	errors?: Record<string, string>;
}

export interface IdentificadorArquivoDTO {
	codigoVerificador: string;
	codigoCrc: string;
	turnstileToken?: string;
}

export interface IdentificadorArquivoResponseDTO {
	success: boolean;
	message: string;
	dados?: IdentificadorArquivoDTO;
	errors?: Record<string, string>;
}

export interface PortletConfig {
	validarDocumentoUrl: string;
	consultarIdentificadorUrl: string;
	portletNamespace: string;
	turnstileSiteKey: string;
}