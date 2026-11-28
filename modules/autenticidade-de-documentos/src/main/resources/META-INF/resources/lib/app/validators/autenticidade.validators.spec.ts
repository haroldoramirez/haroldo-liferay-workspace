import { FormControl } from '@angular/forms';
import {
	arquivoPdfValidator,
	codigoIdentificadorValidator,
	formatarTamanhoArquivo,
	MAX_PDF_SIZE_BYTES,
	validarArquivoPdf
} from './autenticidade.validators';

describe('autenticidade.validators', () => {
	it('deve aceitar arquivo PDF válido', () => {
		const pdf = new File(['%PDF-1.7 conteudo'], 'certidao.pdf', {
			type: 'application/pdf'
		});

		expect(validarArquivoPdf(pdf)).toBeNull();

		const control = new FormControl<File | null>(pdf, arquivoPdfValidator());
		expect(control.valid).toBe(true);
	});

	it('deve rejeitar arquivo com extensão diferente de PDF', () => {
		const doc = new File(['conteudo'], 'documento.docx', {
			type: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
		});

		expect(validarArquivoPdf(doc)).toEqual({ formatoInvalido: true });
	});

	it('deve rejeitar arquivo com MIME diferente de PDF', () => {
		const fakePdf = new File(['conteudo'], 'falso.pdf', {
			type: 'text/plain'
		});

		expect(validarArquivoPdf(fakePdf)).toEqual({ formatoInvalido: true });
	});

	it('deve rejeitar arquivo PDF vazio', () => {
		const vazio = new File([], 'vazio.pdf', { type: 'application/pdf' });

		expect(validarArquivoPdf(vazio)).toEqual({ arquivoVazio: true });
	});

	it('deve rejeitar arquivo PDF acima do limite máximo', () => {
		const grande = new File(['%PDF-1.7'], 'grande.pdf', {
			type: 'application/pdf'
		});
		Object.defineProperty(grande, 'size', { value: MAX_PDF_SIZE_BYTES + 1 });

		expect(validarArquivoPdf(grande)).toEqual({ tamanhoExcedido: true });
	});

	it('deve validar códigos de identificador corretamente', () => {
		const validator = codigoIdentificadorValidator();

		expect(validator(new FormControl('01234567'))).toBeNull();
		expect(validator(new FormControl('8A9B-0C1D_2E.3F'))).toBeNull();
		expect(validator(new FormControl('AB'))).toEqual({ codigoCurto: true });
		expect(validator(new FormControl('A'.repeat(65)))).toEqual({
			codigoLongo: true
		});
		expect(validator(new FormControl('CRC INVÁLIDO!'))).toEqual({
			codigoInvalido: true
		});
	});

	it('deve formatar tamanhos de arquivo em B, KB e MB', () => {
		expect(formatarTamanhoArquivo(512)).toBe('512 B');
		expect(formatarTamanhoArquivo(2048)).toBe('2.0 KB');
		expect(formatarTamanhoArquivo(2 * 1024 * 1024)).toBe('2.00 MB');
	});
});