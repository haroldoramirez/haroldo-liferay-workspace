import { Component, computed, input } from '@angular/core';
import { SerieGrafico } from '../../models/server-metrics.model';
import { paraNumeroSeguro } from '../../utils/formatters.util';

interface SerieRenderizada {
	nome: string;
	cor: string;
	polyline: string;
	areaPath: string;
	ultimoValor: number;
	ultimoX: number;
	ultimoY: number;
}

@Component({
	selector: 'app-grafico-linha',
	standalone: true,
	templateUrl: './grafico-linha.component.html',
	styleUrl: './grafico-linha.component.css'
})
export class GraficoLinhaComponent {
	readonly titulo = input.required<string>();
	readonly subtitulo = input<string>('');
	readonly series = input<SerieGrafico[]>([]);
	readonly rotulos = input<string[]>([]);
	readonly unidade = input<string>('%');
	readonly valorMaximo = input<number>(100);
	readonly autoEscala = input<boolean>(false);
	readonly inteiros = input<boolean>(false);

	formatarValorLegenda(valor: number): string {
		const numerico = paraNumeroSeguro(valor, 0);
		if (this.inteiros()) {
			return `${Math.round(numerico).toLocaleString('pt-BR')}${this.unidade()}`;
		}
		return `${numerico.toFixed(1)}${this.unidade()}`;
	}

	readonly largura = 520;
	readonly altura = 180;
	readonly padEsquerda = computed(() => (this.unidade().trim().length > 2 ? 68 : 44));
	readonly padDireita = 14;
	readonly padTopo = 14;
	readonly padBase = 24;

	readonly maximoEfetivo = computed(() => {
		if (!this.autoEscala()) {
			return Math.max(1, this.valorMaximo());
		}
		let maior = 0;
		for (const serie of this.series()) {
			for (const valor of serie.valores ?? []) {
				const numerico = paraNumeroSeguro(valor, 0);
				if (numerico > maior) {
					maior = numerico;
				}
			}
		}
		if (maior <= 0) {
			return Math.max(4, this.valorMaximo());
		}
		const comFolga = maior * 1.25;
		const passo = comFolga > 100 ? 20 : comFolga > 20 ? 10 : 4;
		return Math.max(4, Math.ceil(comFolga / passo) * passo);
	});

	readonly linhasGrade = computed(() => {
		const max = this.maximoEfetivo();
		const alturaUtil = this.altura - this.padTopo - this.padBase;
		return [0, 0.25, 0.5, 0.75, 1].map((fator) => {
			const y = this.padTopo + alturaUtil * (1 - fator);
			const valor = Math.round(max * fator);
			return { y, rotulo: `${valor}${this.unidade()}` };
		});
	});

	readonly temDados = computed(() => this.rotulos().length >= 2);

	readonly primeiroRotulo = computed(() => {
		const lista = this.rotulos();
		return lista.length > 0 ? lista[0] : '';
	});

	readonly rotuloMeio = computed(() => {
		const lista = this.rotulos();
		if (lista.length < 3) {
			return '';
		}
		return lista[Math.floor(lista.length / 2)];
	});

	readonly ultimoRotulo = computed(() => {
		const lista = this.rotulos();
		return lista.length > 0 ? lista[lista.length - 1] : '';
	});

	readonly seriesRenderizadas = computed<SerieRenderizada[]>(() => {
		const listaSeries = this.series();
		const max = this.maximoEfetivo();
		const padEsq = this.padEsquerda();
		const larguraUtil = this.largura - padEsq - this.padDireita;
		const alturaUtil = this.altura - this.padTopo - this.padBase;
		const baseY = this.padTopo + alturaUtil;

		return listaSeries.map((serie) => {
			const valores = serie.valores ?? [];
			const total = valores.length;
			if (total === 0) {
				return {
					nome: serie.nome,
					cor: serie.cor,
					polyline: '',
					areaPath: '',
					ultimoValor: 0,
					ultimoX: padEsq,
					ultimoY: baseY
				};
			}

			const passoX = total > 1 ? larguraUtil / (total - 1) : 0;
			const coords = valores.map((valor, idx) => {
				const numerico = paraNumeroSeguro(valor, 0);
				const clamped = Math.min(max, Math.max(0, numerico));
				const x = padEsq + idx * passoX;
				const y = this.padTopo + alturaUtil * (1 - clamped / max);
				return { x: Number(x.toFixed(1)), y: Number(y.toFixed(1)), valor: clamped };
			});

			const polyline = coords.map((p) => `${p.x},${p.y}`).join(' ');
			const primeiro = coords[0];
			const ultimo = coords[coords.length - 1];
			const areaPath =
				coords.length >= 2
					? `M ${primeiro.x} ${baseY} ` +
					  coords.map((p) => `L ${p.x} ${p.y}`).join(' ') +
					  ` L ${ultimo.x} ${baseY} Z`
					: '';

			return {
				nome: serie.nome,
				cor: serie.cor,
				polyline,
				areaPath,
				ultimoValor: ultimo.valor,
				ultimoX: ultimo.x,
				ultimoY: ultimo.y
			};
		});
	});
}
