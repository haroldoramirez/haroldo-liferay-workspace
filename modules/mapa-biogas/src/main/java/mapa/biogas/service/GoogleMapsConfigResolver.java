package mapa.biogas.service;

import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.Validator;

import mapa.biogas.constants.MapaBiogasPortletKeys;

/**
 * Resolve a chave da API do Google Maps seguindo a ordem de precedência:
 * propriedade JVM (-D) > variável de ambiente > portal-ext.properties > vazio
 * (quando vazio, o front-end utiliza o Google Maps em modo embed sem exigir chave).
 */
public class GoogleMapsConfigResolver {

	public static String resolveApiKey() {
		return resolveConfigValue(
			MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_PROPERTY,
			MapaBiogasPortletKeys.GOOGLE_MAPS_API_KEY_ENV,
			"");
	}

	static String resolveConfigValue(
		String propertyName, String envName, String defaultValue) {

		String systemProp = System.getProperty(propertyName);

		if (Validator.isNotNull(systemProp)) {
			return systemProp.trim();
		}

		String envValue = System.getenv(envName);

		if (Validator.isNotNull(envValue)) {
			return envValue.trim();
		}

		try {
			String portalProp = PropsUtil.get(propertyName);

			if (Validator.isNotNull(portalProp)) {
				return portalProp.trim();
			}
		}
		catch (Throwable ignored) {
			// Em testes unitários fora do container OSGi, PropsUtil pode não estar inicializado.
		}

		return defaultValue;
	}

}
