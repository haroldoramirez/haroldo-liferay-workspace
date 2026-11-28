package mapa.biogas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mapa.biogas.constants.MapaBiogasPortletKeys;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GoogleMapsConfigResolverTest {

	@AfterEach
	void tearDown() {
		System.clearProperty(MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_PROPERTY);
	}

	@Test
	void deveResolverChaveViaSystemPropertyQuandoInformada() {
		System.setProperty(
			MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_PROPERTY,
			"  AIzaSyTestKey123  ");

		assertEquals("AIzaSyTestKey123", GoogleMapsConfigResolver.resolveApiKey());
	}

	@Test
	void deveRetornarValorPadraoQuandoNenhumaConfiguracaoForInformada() {
		assertEquals(
			"fallback-value",
			GoogleMapsConfigResolver.resolveConfigValue(
				"mapa.biogas.prop.inexistente",
				"MAPA_BIOGAS_ENV_INEXISTENTE",
				"fallback-value"));
	}

}
