import { provideHttpClient } from '@angular/common/http';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { describe, expect, it, vi } from 'vitest';
import { appRoutes } from '../../app.routes';
import { NodeSnapshot } from '../../models/server-metrics.model';
import { MonitoramentoService } from '../../services/monitoramento.service';
import { criarClusterMock, criarMetricasMock } from '../../testing/metricas.mock';
import { VisaoClusterComponent } from './visao-cluster.component';

describe('VisaoClusterComponent', () => {
	function criarCluster9Nos() {
		const nos: NodeSnapshot[] = [];
		for (let i = 1; i <= 9; i++) {
			const id = `no-0${i}`;
			const offline = i === 9;
			nos.push({
				id,
				nome: `Nó 0${i}`,
				url: `http://10.0.0.1${i}:8080`,
				local: false,
				online: !offline,
				statusGeral: offline ? 'OFFLINE' : i === 8 ? 'ATENCAO' : 'SAUDAVEL',
				latenciaMs: offline ? 3000 : 12 + i,
				erro: offline ? 'Connection refused' : '',
				metricas: offline
					? undefined
					: criarMetricasMock({
							statusGeral: i === 8 ? 'ATENCAO' : 'SAUDAVEL'
					  })
			});
		}

		return criarClusterMock(undefined, {
			modoCluster: true,
			statusGeral: 'CRITICO',
			totalNos: 9,
			nosOnline: 8,
			nosOffline: 1,
			nosSaudaveis: 7,
			nosAtencao: 1,
			nosCriticos: 0,
			resumoCluster: {
				cpuMediaSistemaPercent: 32.5,
				cpuMediaJvmPercent: 14.2,
				heapUsadoTotalBytes: 8589934592,
				heapMaximoTotalBytes: 17179869184,
				heapUsoMedioPercent: 50.0,
				ramUsadaTotalBytes: 68719476736,
				ramTotalBytes: 137438953472,
				ramUsoMedioPercent: 50.0,
				threadsAtivasTotal: 672,
				deadlocksTotal: 0,
				requisicoesTotalCluster: 99600,
				requisicoesPorSegundoTotal: 148.0,
				requisicoesUltimoMinutoTotal: 7840,
				requisicoesEmAndamentoTotal: 32,
				errosHttpTotal: 24,
				tempoMedioRespostaClusterMs: 38.4
			},
			nos
		});
	}

	it('deve exibir os 9 nós, métricas consolidadas de requisições e filtrar nós offline', async () => {
		await TestBed.configureTestingModule({
			imports: [VisaoClusterComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideRouter(appRoutes)
			]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.aplicarClusterSnapshot(criarCluster9Nos());

		const fixture = TestBed.createComponent(VisaoClusterComponent);
		fixture.detectChanges();

		const text = fixture.nativeElement.textContent;
		expect(text).toContain('8 / 9 Online');
		expect(text).toContain('148 req/s');
		expect(text).toContain('32 em andamento');
		expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(9);

		fixture.componentInstance.definirFiltro('OFFLINE');
		fixture.detectChanges();
		expect(fixture.nativeElement.querySelectorAll('tbody tr').length).toBe(1);
		expect(fixture.nativeElement.textContent).toContain('Nó 09');
		expect(fixture.nativeElement.textContent).toContain('Connection refused');
	});

	it('deve selecionar o nó e navegar para /no ao clicar em Inspecionar', async () => {
		await TestBed.configureTestingModule({
			imports: [VisaoClusterComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideRouter(appRoutes)
			]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		const router = TestBed.inject(Router);
		const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

		service.aplicarClusterSnapshot(criarCluster9Nos());

		const fixture = TestBed.createComponent(VisaoClusterComponent);
		fixture.detectChanges();

		fixture.componentInstance.inspecionarNo('no-04');

		expect(service.noSelecionadoId()).toBe('no-04');
		expect(navigateSpy).toHaveBeenCalledWith(['/no']);
	});

	it('deve abrir a modal com a lista dos últimos erros do nó selecionado', async () => {
		await TestBed.configureTestingModule({
			imports: [VisaoClusterComponent],
			providers: [
				provideZonelessChangeDetection(),
				provideHttpClient(),
				provideRouter(appRoutes)
			]
		}).compileComponents();

		const service = TestBed.inject(MonitoramentoService);
		service.aplicarClusterSnapshot(criarCluster9Nos());

		const fixture = TestBed.createComponent(VisaoClusterComponent);
		fixture.detectChanges();

		fixture.componentInstance.abrirModalErros('no-02');
		fixture.detectChanges();

		const modal = fixture.nativeElement.querySelector('.modal');
		expect(modal).not.toBeNull();
		expect(modal.textContent).toContain('Últimos Erros HTTP — Nó 02');
		expect(modal.textContent).toContain('/o/api/processar');

		fixture.componentInstance.fecharModalErros();
		fixture.detectChanges();
		expect(fixture.nativeElement.querySelector('.modal')).toBeNull();
	});
});
