import {
	ESTADOS_BRASIL,
	extrairUfDoCodigo,
	listarEstadosPorRegiao,
	resolverEstadoPorCoordenadas,
	resolverLocalizacaoPlanta
} from './brasil-geo.util';

describe('brasil-geo.util', () => {
	it('deve possuir os 27 estados brasileiros cadastrados', () => {
		expect(ESTADOS_BRASIL).toHaveLength(27);
		expect(listarEstadosPorRegiao('Sul').map((e) => e.uf)).toEqual([
			'PR',
			'RS',
			'SC'
		]);
	});

	it('deve extrair a UF do código quando presente', () => {
		expect(extrairUfDoCodigo('BIO-PR-001')).toBe('PR');
		expect(extrairUfDoCodigo('sp_002')).toBe('SP');
		expect(extrairUfDoCodigo('10045')).toBeUndefined();
	});

	it('deve resolver estado e região somente pelas coordenadas quando o código não informar UF', () => {
		const parana = resolverEstadoPorCoordenadas(-25.4284, -49.2733);
		expect(parana.uf).toBe('PR');
		expect(parana.regiao).toBe('Sul');

		const amazonas = resolverEstadoPorCoordenadas(-3.119, -60.0217);
		expect(amazonas.uf).toBe('AM');
		expect(amazonas.regiao).toBe('Norte');

		const bahia = resolverEstadoPorCoordenadas(-12.9714, -38.5014);
		expect(bahia.uf).toBe('BA');
		expect(bahia.regiao).toBe('Nordeste');
	});

	it('deve enriquecer PlantaBiogasDTO preservando os 5 campos originais', () => {
		const enriquecida = resolverLocalizacaoPlanta({
			id: 99,
			nome: 'Usina Teste Sem UF',
			latitude: -22.9068,
			longitude: -43.1729,
			codigo: 'PLT-9901'
		});

		expect(enriquecida.id).toBe(99);
		expect(enriquecida.codigo).toBe('PLT-9901');
		expect(enriquecida.estado).toBe('RJ');
		expect(enriquecida.regiao).toBe('Sudeste');
	});
});
