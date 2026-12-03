package relatorio.sorteio.instantaneo.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import relatorio.sorteio.instantaneo.dto.GanhadorDTO;

/**
 * Gera um arquivo XLSX (OpenXML SpreadsheetML) válido contendo a lista de
 * ganhadores sem dependências externas ao JDK, garantindo total compatibilidade
 * OSGi no Liferay 7.4.
 */
public class GanhadoresXlsxExporter {

	private static final String[] _COLUNAS = {
		"#",
		"Código da Campanha",
		"Nome do Ganhador",
		"CPF",
		"E-mail",
		"Prêmio",
		"Número da Sorte",
		"Data/Hora da Premiação",
		"Status da Entrega"
	};

	private static final double[] _LARGURAS = {
		8, 20, 28, 18, 32, 28, 22, 22, 20
	};

	public byte[] exportar(List<GanhadorDTO> ganhadores) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();

		try (ZipOutputStream zos = new ZipOutputStream(
				baos, StandardCharsets.UTF_8)) {

			writeEntry(zos, "[Content_Types].xml", buildContentTypesXml());
			writeEntry(zos, "_rels/.rels", buildRootRelsXml());
			writeEntry(zos, "xl/workbook.xml", buildWorkbookXml());
			writeEntry(
				zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml());
			writeEntry(zos, "xl/styles.xml", buildStylesXml());
			writeEntry(
				zos, "xl/worksheets/sheet1.xml",
				buildWorksheetXml(ganhadores));
		}

		return baos.toByteArray();
	}

	private void writeEntry(
			ZipOutputStream zos, String path, String content)
		throws IOException {

		ZipEntry entry = new ZipEntry(path);
		zos.putNextEntry(entry);
		zos.write(content.getBytes(StandardCharsets.UTF_8));
		zos.closeEntry();
	}

	private String buildContentTypesXml() {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
			"<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
			"<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
			"<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
			"<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
			"<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
			"<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
			"</Types>";
	}

	private String buildRootRelsXml() {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
			"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
			"<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
			"</Relationships>";
	}

	private String buildWorkbookXml() {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
			"<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
			"xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
			"<sheets>" +
			"<sheet name=\"Ganhadores\" sheetId=\"1\" r:id=\"rId1\"/>" +
			"</sheets>" +
			"</workbook>";
	}

	private String buildWorkbookRelsXml() {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
			"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
			"<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
			"<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" +
			"</Relationships>";
	}

	private String buildStylesXml() {
		return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
			"<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
			"<fonts count=\"2\">" +
			"<font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
			"<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>" +
			"</fonts>" +
			"<fills count=\"3\">" +
			"<fill><patternFill patternType=\"none\"/></fill>" +
			"<fill><patternFill patternType=\"gray125\"/></fill>" +
			"<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF0B5FFF\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
			"</fills>" +
			"<borders count=\"2\">" +
			"<border><left/><right/><top/><bottom/><diagonal/></border>" +
			"<border>" +
			"<left style=\"thin\"><color rgb=\"FFD0D7DE\"/></left>" +
			"<right style=\"thin\"><color rgb=\"FFD0D7DE\"/></right>" +
			"<top style=\"thin\"><color rgb=\"FFD0D7DE\"/></top>" +
			"<bottom style=\"thin\"><color rgb=\"FFD0D7DE\"/></bottom>" +
			"<diagonal/>" +
			"</border>" +
			"</borders>" +
			"<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
			"<cellXfs count=\"2\">" +
			"<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\"/>" +
			"<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>" +
			"</cellXfs>" +
			"</styleSheet>";
	}

	private String buildWorksheetXml(List<GanhadorDTO> ganhadores) {
		StringBuilder sb = new StringBuilder();

		sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
		sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");

		sb.append("<cols>");
		for (int i = 0; i < _LARGURAS.length; i++) {
			int colIdx = i + 1;
			sb.append("<col min=\"").append(colIdx)
				.append("\" max=\"").append(colIdx)
				.append("\" width=\"").append(_LARGURAS[i])
				.append("\" customWidth=\"1\"/>");
		}
		sb.append("</cols>");

		sb.append("<sheetData>");

		// Linha 1: Cabeçalho estilizado (style index 1)
		sb.append("<row r=\"1\">");
		for (int c = 0; c < _COLUNAS.length; c++) {
			appendStringCell(sb, colRef(c, 1), _COLUNAS[c], 1);
		}
		sb.append("</row>");

		// Linhas de dados dos ganhadores (style index 0)
		int rowIndex = 2;
		if (ganhadores != null) {
			for (GanhadorDTO g : ganhadores) {
				sb.append("<row r=\"").append(rowIndex).append("\">");
				appendNumberCell(sb, colRef(0, rowIndex), g.getOrdem(), 0);
				appendStringCell(sb, colRef(1, rowIndex), g.getCodigoCampanha(), 0);
				appendStringCell(sb, colRef(2, rowIndex), g.getNomeGanhador(), 0);
				appendStringCell(sb, colRef(3, rowIndex), g.getCpf(), 0);
				appendStringCell(sb, colRef(4, rowIndex), g.getEmail(), 0);
				appendStringCell(sb, colRef(5, rowIndex), g.getPremio(), 0);
				appendStringCell(sb, colRef(6, rowIndex), g.getNumeroSorte(), 0);
				appendStringCell(sb, colRef(7, rowIndex), g.getDataPremiacao(), 0);
				appendStringCell(sb, colRef(8, rowIndex), g.getStatusEntrega(), 0);
				sb.append("</row>");
				rowIndex++;
			}
		}

		sb.append("</sheetData>");
		sb.append("<autoFilter ref=\"A1:I1\"/>");
		sb.append("</worksheet>");

		return sb.toString();
	}

	private void appendNumberCell(
		StringBuilder sb, String cellRef, int value, int styleIndex) {

		sb.append("<c r=\"").append(cellRef)
			.append("\" s=\"").append(styleIndex)
			.append("\"><v>").append(value).append("</v></c>");
	}

	private void appendStringCell(
		StringBuilder sb, String cellRef, String value, int styleIndex) {

		String safe = escapeXml(value != null ? value : "");
		sb.append("<c r=\"").append(cellRef)
			.append("\" t=\"inlineStr\" s=\"").append(styleIndex)
			.append("\"><is><t>").append(safe).append("</t></is></c>");
	}

	private String colRef(int colZeroBased, int rowOneBased) {
		char colLetter = (char)('A' + colZeroBased);
		return String.valueOf(colLetter) + rowOneBased;
	}

	private String escapeXml(String input) {
		StringBuilder sb = new StringBuilder(input.length());
		for (int i = 0; i < input.length(); i++) {
			char c = input.charAt(i);
			switch (c) {
				case '&':
					sb.append("&amp;");
					break;
				case '<':
					sb.append("&lt;");
					break;
				case '>':
					sb.append("&gt;");
					break;
				case '"':
					sb.append("&quot;");
					break;
				case '\'':
					sb.append("&apos;");
					break;
				default:
					if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
						sb.append(c);
					}
			}
		}
		return sb.toString();
	}

}
