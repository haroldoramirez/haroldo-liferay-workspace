import { PlantaBiogasDTO } from '../models/mapa-biogas.model';

/**
 * Dataset JSON local de fallback utilizado apenas quando o portlet é executado
 * fora do Liferay (sem `data-listar-plantas-url`). Em produção no Liferay, os
 * dados são fornecidos pelo MVCResourceCommand `/mapa/plantas` (pronto para API).
 */
export const PLANTAS_BIOGAS_FALLBACK: readonly PlantaBiogasDTO[] = [
	{
		id: 1,
		nome: 'Usina Biogás Itaipu — Foz do Iguaçu',
		latitude: -25.4081,
		longitude: -54.5889,
		codigo: 'BIO-PR-001'
	},
	{
		id: 2,
		nome: 'Planta Biogás Toledo Agroenergia',
		latitude: -24.7246,
		longitude: -53.7412,
		codigo: 'BIO-PR-002'
	},
	{
		id: 3,
		nome: 'Unidade Biogás Chapecó Suinocultura',
		latitude: -27.1004,
		longitude: -52.6152,
		codigo: 'BIO-SC-001'
	},
	{
		id: 4,
		nome: 'Central Biometano Caxias do Sul',
		latitude: -29.1678,
		longitude: -51.1794,
		codigo: 'BIO-RS-001'
	},
	{
		id: 5,
		nome: 'Usina Biogás Ribeirão Preto Cana',
		latitude: -21.1775,
		longitude: -47.8103,
		codigo: 'BIO-SP-001'
	},
	{
		id: 6,
		nome: 'Planta Biometano Paulínia Resíduos',
		latitude: -22.7611,
		longitude: -47.1544,
		codigo: 'BIO-SP-002'
	},
	{
		id: 7,
		nome: 'Unidade Biogás Uberlândia Agro',
		latitude: -18.9186,
		longitude: -48.2772,
		codigo: 'BIO-MG-001'
	},
	{
		id: 8,
		nome: 'Central Biogás Seropédica',
		latitude: -22.7439,
		longitude: -43.7075,
		codigo: 'BIO-RJ-001'
	},
	{
		id: 9,
		nome: 'Planta Biogás Rio Verde Energia',
		latitude: -17.7923,
		longitude: -50.9192,
		codigo: 'BIO-GO-001'
	},
	{
		id: 10,
		nome: 'Usina Biogás Sorriso Agronegócio',
		latitude: -12.5425,
		longitude: -55.7211,
		codigo: 'BIO-MT-001'
	},
	{
		id: 11,
		nome: 'Unidade Biogás Dourados Bioenergia',
		latitude: -22.2231,
		longitude: -54.812,
		codigo: 'BIO-MS-001'
	},
	{
		id: 12,
		nome: 'Central Biometano Caucaia',
		latitude: -3.7327,
		longitude: -38.6531,
		codigo: 'BIO-CE-001'
	},
	{
		id: 13,
		nome: 'Planta Biogás Jaboatão dos Guararapes',
		latitude: -8.1128,
		longitude: -35.0147,
		codigo: 'BIO-PE-001'
	},
	{
		id: 14,
		nome: 'Usina Biogás Feira de Santana',
		latitude: -12.2664,
		longitude: -38.9663,
		codigo: 'BIO-BA-001'
	},
	{
		id: 15,
		nome: 'Unidade Biogás Paragominas',
		latitude: -2.9961,
		longitude: -47.3526,
		codigo: 'BIO-PA-001'
	},
	{
		id: 16,
		nome: 'Planta Biogás Manaus Bioenergia',
		latitude: -3.119,
		longitude: -60.0217,
		codigo: 'BIO-AM-001'
	}
];
