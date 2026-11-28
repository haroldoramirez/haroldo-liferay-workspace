package mapa.biogas.portlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;

import javax.portlet.RenderRequest;

import mapa.biogas.constants.MapaBiogasPortletKeys;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MapaBiogasPortletTest {

	@AfterEach
	void tearDown() {
		System.clearProperty(MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_PROPERTY);
	}

	@Test
	void deveEstenderMVCPortletEPossuirConstantesDoBrasilDefinidas() {
		MapaBiogasPortlet portlet = new MapaBiogasPortlet();

		assertTrue(portlet instanceof MVCPortlet);
		assertEquals("mapabiogas", MapaBiogasPortletKeys.MapaBiogasPortlet);
		assertEquals(
			"/mapa/plantas", MapaBiogasPortletKeys.RESOURCE_LISTAR_PLANTAS);
		assertEquals(-14.2350, MapaBiogasPortletKeys.BRASIL_DEFAULT_LAT);
		assertEquals(-51.9253, MapaBiogasPortletKeys.BRASIL_DEFAULT_LNG);
		assertEquals(4, MapaBiogasPortletKeys.BRASIL_DEFAULT_ZOOM);
	}

	@Test
	void deveInjetarAtributosPadraoDoMapaNoRenderRequest() {
		System.setProperty(
			MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_PROPERTY,
			"test-maps-key");

		MapaBiogasPortlet portlet = new MapaBiogasPortlet();
		RenderRequest renderRequest = mock(RenderRequest.class);

		portlet.populateMapAttributes(renderRequest);

		verify(renderRequest).setAttribute("googleMapsApiKey", "test-maps-key");
		verify(renderRequest).setAttribute(
			"defaultLat",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_LAT));
		verify(renderRequest).setAttribute(
			"defaultLng",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_LNG));
		verify(renderRequest).setAttribute(
			"defaultZoom",
			String.valueOf(MapaBiogasPortletKeys.BRASIL_DEFAULT_ZOOM));
	}

}
