package relatorio.sorteio.instantaneo.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.dto.GanhadorDTO;

class GanhadoresXlsxExporterTest {

	@Test
	void deveGerarArquivoXlsxValidoComCabecalhoEGanhadores() throws Exception {
		GanhadoresXlsxExporter exporter = new GanhadoresXlsxExporter();

		List<GanhadorDTO> ganhadores = List.of(
			new GanhadorDTO(
				1, "2026001", "Ana & Silva", "***.123.456-**",
				"ana.silva1@exemplo.com.br", "Pix Instantâneo R$ 100,00",
				"2026001-123456", "15/01/2026 14:30:00", "Entregue"));

		byte[] bytes = exporter.exportar(ganhadores);

		assertTrue(bytes.length > 0);
		assertTrue(bytes[0] == 'P' && bytes[1] == 'K');

		Map<String, String> entries = new HashMap<>();

		try (ZipInputStream zis = new ZipInputStream(
				new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {

			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null) {
				entries.put(
					entry.getName(),
					new String(zis.readAllBytes(), StandardCharsets.UTF_8));
			}
		}

		assertTrue(entries.containsKey("[Content_Types].xml"));
		assertTrue(entries.containsKey("_rels/.rels"));
		assertTrue(entries.containsKey("xl/workbook.xml"));
		assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"));
		assertTrue(entries.containsKey("xl/styles.xml"));

		String sheetXml = entries.get("xl/worksheets/sheet1.xml");
		assertNotNull(sheetXml);
		assertTrue(sheetXml.contains("Nome do Ganhador"));
		assertTrue(sheetXml.contains("Ana &amp; Silva"));
		assertTrue(sheetXml.contains("2026001-123456"));
		assertTrue(sheetXml.contains("Pix Instantâneo R$ 100,00"));
	}

}
