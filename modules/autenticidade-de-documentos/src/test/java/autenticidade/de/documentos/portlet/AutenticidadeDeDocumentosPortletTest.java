package autenticidade.de.documentos.portlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import autenticidade.de.documentos.constants.AutenticidadeDeDocumentosPortletKeys;

import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;

import javax.portlet.RenderRequest;

import org.junit.jupiter.api.Test;

class AutenticidadeDeDocumentosPortletTest {

	@Test
	void deveEstenderMVCPortletEPossuirConstantesDefinidas() {
		AutenticidadeDeDocumentosPortlet portlet =
			new AutenticidadeDeDocumentosPortlet();

		assertTrue(portlet instanceof MVCPortlet);
		assertEquals(
			"autenticidadededocumentos",
			AutenticidadeDeDocumentosPortletKeys.AutenticidadeDeDocumentosPortlet);
		assertEquals(
			"/documento/validar",
			AutenticidadeDeDocumentosPortletKeys.RESOURCE_VALIDAR_DOCUMENTO);
		assertEquals(
			"/documento/identificador",
			AutenticidadeDeDocumentosPortletKeys.RESOURCE_CONSULTAR_IDENTIFICADOR);
	}

	@Test
	void deveInjetarTurnstileSiteKeyNoRenderRequest() {
		AutenticidadeDeDocumentosPortlet portlet =
			new AutenticidadeDeDocumentosPortlet();
		RenderRequest renderRequest = mock(RenderRequest.class);

		portlet.populateTurnstileAttributes(renderRequest);

		verify(renderRequest).setAttribute(
			"turnstileSiteKey",
			AutenticidadeDeDocumentosPortletKeys.TURNSTILE_TEST_SITE_KEY);
	}

}