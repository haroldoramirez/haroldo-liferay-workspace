import { provideHttpClient } from '@angular/common/http';
import {
	HttpTestingController,
	provideHttpClientTesting
} from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { afterEach, describe, expect, it } from 'vitest';
import { PortletConfig } from '../models/server-metrics.model';
import { criarClusterMock, criarMetricasMock } from '../testing/metricas.mock';
import { PORTLET_CONFIG } from '../tokens/portlet-config.token';
import { MonitoramentoService } from './monitoramento.service';

describe('MonitoramentoService', () => {
	let httpTesting: HttpTestingController | null = null;

	afterEach(() => {
		httpTesting?.verify();
		httpTesting = null;
	});

	function setup(config: Partial<PortletConfig> = {}) {
		TestBed.configureTestingModule({
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideHttpClientTesting(),
				{
					provide: PORTLET_CONFIG,
					useValue: {
						obterMetricasUrl: '/api/metricas/status',
						executarGcUrl: '/api/metricas/gc',
						pageToken: 'tok-sessao-123',
						portletNamespace: '_monitoramento_',
						usuario: { autenticado: true, nome: 'Haroldo', email: 'h@ex.com' },
						...config
					} satisfies PortletConfig
				}
			]
		});

		httpTesting = TestBed.inject(HttpTestingController);
		return TestBed.inject(MonitoramentoService);
	}

	it('deve consultar métricas do cluster via GET, atualizar sinais e acumular histórico', () => {
		const service = setup();
		const cluster = criarClusterMock();

		let received = false;
		service.carregarMetricas().subscribe((res) => {
			received = res.success;
		});

		const req = httpTesting!.expectOne((r) =>
			r.url.startsWith('/api/metricas/status?_ts=')
		);
		expect(req.request.method).toBe('GET');
		expect(req.request.headers.get('Cache-Control')).toContain('no-cache');
		expect(req.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
		expect(req.request.headers.get('X-Monitoramento-Page-Token')).toBe('tok-sessao-123');
		req.flush({
			success: true,
			message: 'OK',
			cluster
		});

		expect(received).toBe(true);
		expect(service.totalColetas()).toBe(1);
		expect(service.cluster()?.totalNos).toBe(1);
		expect(service.metricas()?.ambiente.hostname).toBe('srv-liferay-01');
		expect(service.historicoCluster().length).toBe(1);
		expect(service.historico().length).toBe(1);
		expect(service.historico()[0].requisicoesPorSegundo).toBe(19);
		expect(service.erro()).toBeNull();
	});

	it('deve solicitar Garbage Collection via POST enviando o nodeId selecionado', () => {
		const service = setup();
		service.aplicarClusterSnapshot(criarClusterMock());

		service.executarGarbageCollection('no-01').subscribe();

		const req = httpTesting!.expectOne('/api/metricas/gc');
		expect(req.request.method).toBe('POST');
		expect(req.request.body).toEqual({ nodeId: 'no-01' });
		expect(req.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
		expect(req.request.headers.get('X-Monitoramento-Page-Token')).toBe('tok-sessao-123');
		req.flush({
			success: true,
			nodeId: 'no-01',
			nodeNome: 'Nó 01',
			message: 'GC concluído.',
			heapAntesBytes: 1500000000,
			heapDepoisBytes: 1073741824,
			memoriaLiberadaBytes: 426258176,
			cluster: criarClusterMock(),
			metricas: criarMetricasMock()
		});

		expect(service.ultimoResultadoGc()?.memoriaLiberadaBytes).toBe(426258176);
		expect(service.executandoGc()).toBe(false);
	});

	it('deve retornar erro quando URL de métricas não estiver configurada', () => {
		const service = setup({ obterMetricasUrl: '' });
		let errorMessage = '';

		service.carregarMetricas().subscribe({
			error: (err) => {
				errorMessage = err.message;
			}
		});

		expect(errorMessage).toContain('não configurada');
		expect(service.erro()).toContain('não configurada');
	});

	it('deve alternar auto-refresh, intervalo e seleção de nó', () => {
		const service = setup();

		expect(service.autoRefreshAtivo()).toBe(true);
		service.alternarAutoRefresh();
		expect(service.autoRefreshAtivo()).toBe(false);

		service.definirIntervaloMs(10000);
		expect(service.intervaloMs()).toBe(10000);

		service.selecionarNo('no-05');
		expect(service.noSelecionadoId()).toBe('no-05');
	});

	it('deve normalizar longs serializados como string pelo Liferay e agregar 1 nó online com 12 offline', () => {
		const service = setup();
		const base = criarClusterMock();
		const nosOffline = Array.from({ length: 12 }, (_, idx) => ({
			id: `no-off-${idx + 1}`,
			nome: `Nó Offline ${idx + 1}`,
			url: `http://10.0.0.${idx + 20}:8080`,
			local: false,
			online: false,
			statusGeral: 'OFFLINE' as const,
			latenciaMs: 3000,
			erro: 'Connection refused'
		}));

		// Simula JSONObjectImpl do Liferay serializando campos long como string
		const snapshotComStrings = {
			...base,
			modoCluster: true,
			totalNos: 13,
			nosOnline: 1,
			nosOffline: 12,
			resumoCluster: {
				...base.resumoCluster,
				requisicoesPorSegundoTotal: '250' as unknown as number,
				requisicoesTotalCluster: '15000' as unknown as number,
				requisicoesUltimoMinutoTotal: '4800' as unknown as number,
				requisicoesEmAndamentoTotal: '18' as unknown as number
			},
			nos: [
				{
					...base.nos[0],
					metricas: {
						...base.nos[0].metricas!,
						requisicoes: {
							...base.nos[0].metricas!.requisicoes,
							requisicoesPorSegundo: '250' as unknown as number,
							totalRequisicoes: '15000' as unknown as number,
							requisicoesUltimoMinuto: '4800' as unknown as number,
							emAndamento: '18' as unknown as number
						}
					}
				},
				...nosOffline
			]
		};

		service.aplicarClusterSnapshot(snapshotComStrings);

		expect(service.cluster()?.resumoCluster.requisicoesPorSegundoTotal).toBe(250);
		expect(service.historicoCluster().length).toBe(1);
		expect(service.historicoCluster()[0].requisicoesPorSegundo).toBe(250);
		expect(service.historicoCluster()[0].requisicoesEmAndamento).toBe(18);
	});
});
