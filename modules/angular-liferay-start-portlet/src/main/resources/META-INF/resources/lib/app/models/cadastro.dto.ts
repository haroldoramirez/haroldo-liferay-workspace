export interface CadastroDTO {
	nomeRazaoSocial: string;
	telefone: string;
	cpfCnpj: string;
	dataNascimento: string;
}

export interface CadastroResponseDTO {
	success: boolean;
	message: string;
	dados?: CadastroDTO;
	errors?: Record<string, string>;
}

export interface PortletConfig {
	salvarCadastroUrl: string;
	portletNamespace: string;
}
