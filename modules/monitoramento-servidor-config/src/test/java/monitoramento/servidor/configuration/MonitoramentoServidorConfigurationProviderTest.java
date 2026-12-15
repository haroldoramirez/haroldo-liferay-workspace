package monitoramento.servidor.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider.NodeEndpoint;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MonitoramentoServidorConfigurationProviderTest {

	@AfterEach
	void tearDown() {
		System.clearProperty(MonitoramentoServidorConfigurationProvider.SYS_PROP_NOS_URLS);
		System.clearProperty(MonitoramentoServidorConfigurationProvider.SYS_PROP_TOKEN);
		System.clearProperty(MonitoramentoServidorConfigurationProvider.SYS_PROP_TIMEOUT_MS);
	}

	@Test
	void deveIniciarDesabilitadoComValoresPadrao() {
		MonitoramentoServidorConfigurationProvider provider =
			new MonitoramentoServidorConfigurationProvider();

		assertFalse(provider.isClusterHttpHabilitado());
		assertTrue(provider.getNosConfigurados().isEmpty());
		assertEquals("", provider.getTokenAutenticacao());
		assertEquals(
			MonitoramentoServidorConfigurationProvider.DEFAULT_TIMEOUT_MS,
			provider.getTimeoutHttpMs());
	}

	@Test
	void deveAplicarConfiguracoesDeClusterEAjustarLimitesDeTimeout() {
		MonitoramentoServidorConfigurationProvider provider =
			new MonitoramentoServidorConfigurationProvider();

		provider.applyValues(
			true,
			new String[] {
				"Liferay-01|http://10.0.0.11:8080/",
				"https://10.0.0.12:8443//",
				"invalido",
				"   "
			},
			"  segredo-cluster  ",
			100);

		assertTrue(provider.isClusterHttpHabilitado());
		assertEquals("segredo-cluster", provider.getTokenAutenticacao());
		assertEquals(
			MonitoramentoServidorConfigurationProvider.MIN_TIMEOUT_MS,
			provider.getTimeoutHttpMs());

		List<NodeEndpoint> nos = provider.getNosConfigurados();
		assertEquals(2, nos.size());
		assertEquals("no-01", nos.get(0).getId());
		assertEquals("Liferay-01", nos.get(0).getNome());
		assertEquals(
			"http://10.0.0.11:8080/o/monitoramento-servidor-node/metrics",
			nos.get(0).getMetricsEndpointUrl());
		assertEquals(
			"http://10.0.0.11:8080/o/monitoramento-servidor-node/gc",
			nos.get(0).getGcEndpointUrl());

		assertEquals("no-02", nos.get(1).getId());
		assertEquals("Nó 02", nos.get(1).getNome());
		assertEquals("https://10.0.0.12:8443", nos.get(1).getBaseUrl());
	}

	@Test
	void deveLimitarTimeoutAoValorMaximoPermitido() {
		MonitoramentoServidorConfigurationProvider provider =
			new MonitoramentoServidorConfigurationProvider();

		provider.applyValues(false, null, "", 999_999);

		assertEquals(
			MonitoramentoServidorConfigurationProvider.MAX_TIMEOUT_MS,
			provider.getTimeoutHttpMs());
	}

	@Test
	void deveAplicarFallbackViaPropriedadesDeSistemaQuandoConfiguracaoEstiverVazia() {
		System.setProperty(
			MonitoramentoServidorConfigurationProvider.SYS_PROP_NOS_URLS,
			"Nó A|http://10.0.0.21:8080,http://10.0.0.22:8080");
		System.setProperty(
			MonitoramentoServidorConfigurationProvider.SYS_PROP_TOKEN,
			"token-jvm");
		System.setProperty(
			MonitoramentoServidorConfigurationProvider.SYS_PROP_TIMEOUT_MS,
			"4500");

		MonitoramentoServidorConfigurationProvider provider =
			new MonitoramentoServidorConfigurationProvider();
		provider.applyValues(false, null, "", 0);

		assertTrue(provider.isClusterHttpHabilitado());
		assertEquals(2, provider.getNosConfigurados().size());
		assertEquals("Nó A", provider.getNosConfigurados().get(0).getNome());
		assertEquals("token-jvm", provider.getTokenAutenticacao());
		assertEquals(4500, provider.getTimeoutHttpMs());
	}

	@Test
	void deveExporCategoriaMonitoramentoNaSecaoPlatform() {
		MonitoramentoServidorConfigurationCategory category =
			new MonitoramentoServidorConfigurationCategory();

		assertEquals("monitoramento-servidor", category.getCategoryKey());
		assertEquals("platform", category.getCategorySection());
		assertEquals("cog", category.getCategoryIcon());
	}

}
