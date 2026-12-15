export type NivelIndicador = 'saudavel' | 'atencao' | 'critico';

const UNIDADES_BYTES = ['B', 'KB', 'MB', 'GB', 'TB'];

export function formatarBytes(bytes: number | null | undefined): string {
	if (bytes === null || bytes === undefined || !Number.isFinite(bytes)) {
		return 'N/D';
	}
	if (bytes < 0) {
		return 'Ilimitado';
	}
	if (bytes === 0) {
		return '0 B';
	}

	let valor = bytes;
	let indice = 0;
	while (valor >= 1024 && indice < UNIDADES_BYTES.length - 1) {
		valor /= 1024;
		indice++;
	}

	const casas = indice === 0 ? 0 : valor >= 100 ? 1 : 2;
	return `${valor.toFixed(casas)} ${UNIDADES_BYTES[indice]}`;
}

export function formatarPercentual(valor: number | null | undefined): string {
	if (valor === null || valor === undefined || !Number.isFinite(valor) || valor < 0) {
		return 'N/D';
	}
	return `${valor.toFixed(1)}%`;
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
	valor: number | null | undefined,
	limiteAtencao = 75,
	limiteCritico = 90
): NivelIndicador {
	if (valor === null || valor === undefined || !Number.isFinite(valor) || valor < 0) {
		return 'saudavel';
	}
	if (valor >= limiteCritico) {
		return 'critico';
	}
	if (valor >= limiteAtencao) {
		return 'atencao';
	}
	return 'saudavel';
}

export function limitarPercentual(valor: number | null | undefined): number {
	if (valor === null || valor === undefined || !Number.isFinite(valor) || valor < 0) {
		return 0;
	}
	return Math.min(100, Math.max(0, valor));
}

export function formatarNumeroCompacto(valor: number | null | undefined): string {
	if (valor === null || valor === undefined || !Number.isFinite(valor)) {
		return '0';
	}
	if (valor >= 1_000_000) {
		return `${(valor / 1_000_000).toFixed(2)}M`;
	}
	if (valor >= 10_000) {
		return `${(valor / 1_000).toFixed(1)}k`;
	}
	return Math.round(valor).toLocaleString('pt-BR');
}

export function formatarRps(valor: number | null | undefined): string {
	if (valor === null || valor === undefined || !Number.isFinite(valor) || valor <= 0) {
		return '0 req/s';
	}
	const inteiro = Math.max(1, Math.round(valor));
	return `${inteiro.toLocaleString('pt-BR')} req/s`;
}
