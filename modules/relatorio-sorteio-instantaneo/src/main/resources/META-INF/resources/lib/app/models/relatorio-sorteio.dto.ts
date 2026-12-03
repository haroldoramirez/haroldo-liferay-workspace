export interface RelatorioSorteioConsultaDTO {
	codigoCampanha: string;
	dataInicio: string;
	dataFim: string;
	hash?: string;
}

export interface CampanhaDetalhesDTO {
	codigo: string;
	nome: string;
	quantidadeMaximaPremios: number;
	quantidadePremiados: number;
}

export interface ExportarGanhadoresDTO {
	codigoCampanha: string;
	nomeCampanha?: string;
	dataInicio: string;
	dataFim: string;
	quantidadePremiados?: number;
}

export interface RelatorioSorteioResponseDTO {
	success: boolean;
	message: string;
	hash?: string;
	dados?: RelatorioSorteioConsultaDTO;
	campanha?: CampanhaDetalhesDTO;
	errors?: Record<string, string>;
}

export interface RelatorioSorteioResultado {
	filtro: RelatorioSorteioConsultaDTO;
	campanha: CampanhaDetalhesDTO;
	hash?: string;
	message?: string;
}

export interface PortletConfig {
	consultarRelatorioUrl: string;
	exportarGanhadoresUrl: string;
	portletNamespace: string;
}
