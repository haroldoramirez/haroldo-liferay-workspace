export type NivelIndicador = 'saudavel' | 'atencao' | 'critico';

const UNIDADES_BYTES = ['B', 'KB', 'MB', 'GB', 'TB'];

export function paraNumeroSeguro(valor: unknown, padrao = 0): number {
	if (valor === null || valor === undefined || valor === '') {
		return padrao;
	}
	const numero = typeof valor === 'number' ? valor : Number(valor);
	return Number.isFinite(numero) ? numero : padrao;
}

export function formatarBytes(bytes: number | string | null | undefined): string {
	if (bytes === null || bytes === undefined || bytes === '') {
		return 'N/D';
	}
	const numerico = paraNumeroSeguro(bytes, Number.NaN);
	if (!Number.isFinite(numerico)) {
		return 'N/D';
	}
	if (numerico < 0) {
		return 'Ilimitado';
	}
	if (numerico === 0) {
		return '0 B';
	}

	let valor = numerico;
	let indice = 0;
	while (valor >= 1024 && indice < UNIDADES_BYTES.length - 1) {
		valor /= 1024;
		indice++;
	}

	const casas = indice === 0 ? 0 : valor >= 100 ? 1 : 2;
	return `${valor.toFixed(casas)} ${UNIDADES_BYTES[indice]}`;
}

export function formatarPercentual(valor: number | string | null | undefined): string {
	const numerico = paraNumeroSeguro(valor, Number.NaN);
	if (!Number.isFinite(numerico) || numerico < 0) {
		return 'N/D';
	}
	return `${numerico.toFixed(1)}%`;
}

export function formatarHorario(isoString: string | null | undefined): string {
	if (!isoString) {
		return '--:--:--';
	}
	const data = new Date(isoString);
	if (Number.isNaN(data.getTime())) {
		return '--:--:--';
	}
	const h = String(data.getHours()).padStart(2, '0');
	const m = String(data.getMinutes()).padStart(2, '0');
	const s = String(data.getSeconds()).padStart(2, '0');
	return `${h}:${m}:${s}`;
}

export function formatarDataHora(isoString: string | null | undefined): string {
	if (!isoString) {
		return 'N/D';
	}
	const data = new Date(isoString);
	if (Number.isNaN(data.getTime())) {
		return 'N/D';
	}
	const d = String(data.getDate()).padStart(2, '0');
	const mo = String(data.getMonth() + 1).padStart(2, '0');
	const y = data.getFullYear();
	return `${d}/${mo}/${y} ${formatarHorario(isoString)}`;
}

export function nivelPorPercentual(
	valor: number | string | null | undefined,
	limiteAtencao = 75,
	limiteCritico = 90
): NivelIndicador {
	const numerico = paraNumeroSeguro(valor, Number.NaN);
	if (!Number.isFinite(numerico) || numerico < 0) {
		return 'saudavel';
	}
	if (numerico >= limiteCritico) {
		return 'critico';
	}
	if (numerico >= limiteAtencao) {
		return 'atencao';
	}
	return 'saudavel';
}

export function limitarPercentual(valor: number | string | null | undefined): number {
	const numerico = paraNumeroSeguro(valor, Number.NaN);
	if (!Number.isFinite(numerico) || numerico < 0) {
		return 0;
	}
	return Math.min(100, Math.max(0, numerico));
}

export function formatarNumeroCompacto(valor: number | string | null | undefined): string {
	const numerico = paraNumeroSeguro(valor, Number.NaN);
	if (!Number.isFinite(numerico)) {
		return '0';
	}
	if (numerico >= 1_000_000) {
		return `${(numerico / 1_000_000).toFixed(2)}M`;
	}
	if (numerico >= 10_000) {
		return `${(numerico / 1_000).toFixed(1)}k`;
	}
	return Math.round(numerico).toLocaleString('pt-BR');
}

export function formatarRps(valor: number | string | null | undefined): string {
	const numerico = paraNumeroSeguro(valor, Number.NaN);
	if (!Number.isFinite(numerico) || numerico <= 0) {
		return '0 req/s';
	}
	const inteiro = Math.max(1, Math.round(numerico));
	return `${inteiro.toLocaleString('pt-BR')} req/s`;
}

export function classeTextoPorNivel(nivel: NivelIndicador): string {
	if (nivel === 'critico') {
		return 'text-danger';
	}
	if (nivel === 'atencao') {
		return 'text-warning';
	}
	return 'text-success';
}

export function classeBarraPorNivel(nivel: NivelIndicador): string {
	if (nivel === 'critico') {
		return 'bg-danger';
	}
	if (nivel === 'atencao') {
		return 'bg-warning';
	}
	return 'bg-primary';
}

export function classeBadgePorStatus(status: string | null | undefined): string {
	if (status === 'CRITICO' || status === 'OFFLINE') {
		return 'badge-danger';
	}
	if (status === 'ATENCAO') {
		return 'badge-warning';
	}
	return 'badge-success';
}
