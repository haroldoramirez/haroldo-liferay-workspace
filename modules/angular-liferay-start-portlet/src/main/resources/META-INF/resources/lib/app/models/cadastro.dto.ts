export interface UsuarioAutenticadoDTO {
	autenticado: boolean;
	nome: string;
	email: string;
}

export interface EstadoDTO {
	id: number;
	sigla: string;
	nome: string;
}

export interface EstadosResponseDTO {
	success: boolean;
	message: string;
	estados?: EstadoDTO[];
}

export interface CadastroDTO {
	nomeRazaoSocial: string;
	telefone: string;
	cpfCnpj: string;
	dataNascimento: string;
	estado: string;
	hash?: string;
}

export interface CadastroResponseDTO {
	success: boolean;
	message: string;
	hash?: string;
	dados?: CadastroDTO;
	errors?: Record<string, string>;
}

export interface PortletConfig {
	salvarCadastroUrl: string;
	obterEstadosUrl: string;
	portletNamespace: string;
	usuario: UsuarioAutenticadoDTO;
}
