package relatorio.sorteio.instantaneo.portlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import relatorio.sorteio.instantaneo.constants.RelatorioSorteioInstantaneoPortletKeys;

class RelatorioSorteioInstantaneoPortletTest {

	@Test
	void deveInstanciarPortletEExporConstantesCorretas() {
		RelatorioSorteioInstantaneoPortlet portlet =
			new RelatorioSorteioInstantaneoPortlet();

		assertNotNull(portlet);
		assertEquals(
			"relatoriosorteioinstantaneo",
			RelatorioSorteioInstantaneoPortletKeys.
				RelatorioSorteioInstantaneoPortlet);
		assertEquals(
			"/relatorio/consultar",
			RelatorioSorteioInstantaneoPortletKeys.RESOURCE_CONSULTAR_RELATORIO);
		assertEquals(
			"/relatorio/exportar-ganhadores",
			RelatorioSorteioInstantaneoPortletKeys.RESOURCE_EXPORTAR_GANHADORES);
	}

}
