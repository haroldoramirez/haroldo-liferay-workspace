package monitoramento.servidor.configuration;

import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;

/**
 * Provedor reativo das configurações de monitoramento multi-nó via HTTP.
 * Lê os valores definidos no System Settings (OSGi Configuration) com fallback
 * opcional para propriedades JVM (-Dmonitoramento.servidor.*).
 */
@Component(
	configurationPid = "monitoramento.servidor.configuration.MonitoramentoServidorConfiguration",
	immediate = true,
	service = MonitoramentoServidorConfigurationProvider.class
)
public class MonitoramentoServidorConfigurationProvider {

	public static final String HEADER_TOKEN = "X-Monitoramento-Token";
	public static final int DEFAULT_TIMEOUT_MS = 3000;
	public static final int MIN_TIMEOUT_MS = 500;
	public static final int MAX_TIMEOUT_MS = 30000;

	public static final String SYS_PROP_NOS_URLS = "monitoramento.servidor.nos.urls";
	public static final String SYS_PROP_TOKEN = "monitoramento.servidor.token";
	public static final String SYS_PROP_TIMEOUT_MS = "monitoramento.servidor.timeout.ms";

	private volatile boolean _habilitarClusterHttp;
	private volatile List<NodeEndpoint> _nosConfigurados = Collections.emptyList();
	private volatile String _tokenAutenticacao = "";
	private volatile int _timeoutHttpMs = DEFAULT_TIMEOUT_MS;

	public MonitoramentoServidorConfigurationProvider() {
		applyValues(false, null, "", DEFAULT_TIMEOUT_MS);
	}

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		MonitoramentoServidorConfiguration config = ConfigurableUtil.createConfigurable(
			MonitoramentoServidorConfiguration.class, properties);

		applyValues(
			config.habilitarClusterHttp(),
			config.nosClusterUrls(),
			config.tokenAutenticacao(),
			config.timeoutHttpMs());
	}

	public void applyValues(
		boolean habilitarClusterHttp,
		String[] nosClusterUrls,
		String tokenAutenticacao,
		int timeoutHttpMs) {

		List<NodeEndpoint> parsedNodes = parseNodes(nosClusterUrls);
		boolean clusterAtivo = habilitarClusterHttp;

		if (parsedNodes.isEmpty()) {
			String sysPropNodes = System.getProperty(SYS_PROP_NOS_URLS, "").trim();
			if (!sysPropNodes.isEmpty()) {
				parsedNodes = parseNodes(sysPropNodes.split("[,;\\r\\n]+"));
				if (!parsedNodes.isEmpty()) {
					clusterAtivo = true;
				}
			}
		}

		String resolvedToken = tokenAutenticacao != null ? tokenAutenticacao.trim() : "";
		if (resolvedToken.isEmpty()) {
			resolvedToken = System.getProperty(SYS_PROP_TOKEN, "").trim();
		}

		int resolvedTimeout = timeoutHttpMs > 0 ? timeoutHttpMs : DEFAULT_TIMEOUT_MS;
		String sysTimeout = System.getProperty(SYS_PROP_TIMEOUT_MS, "").trim();
		if (timeoutHttpMs <= 0 && !sysTimeout.isEmpty()) {
			try {
				resolvedTimeout = Integer.parseInt(sysTimeout);
			}
			catch (NumberFormatException ignored) {
				resolvedTimeout = DEFAULT_TIMEOUT_MS;
			}
		}
		resolvedTimeout = Math.min(MAX_TIMEOUT_MS, Math.max(MIN_TIMEOUT_MS, resolvedTimeout));

		_habilitarClusterHttp = clusterAtivo;
		_nosConfigurados = Collections.unmodifiableList(parsedNodes);
		_tokenAutenticacao = resolvedToken;
		_timeoutHttpMs = resolvedTimeout;
	}

	public boolean isClusterHttpHabilitado() {
		return _habilitarClusterHttp && !_nosConfigurados.isEmpty();
	}

	public List<NodeEndpoint> getNosConfigurados() {
		return _nosConfigurados;
	}

	public String getTokenAutenticacao() {
		return _tokenAutenticacao;
	}

	public int getTimeoutHttpMs() {
		return _timeoutHttpMs;
	}

	public static List<NodeEndpoint> parseNodes(String[] rawEntries) {
		if (rawEntries == null || rawEntries.length == 0) {
			return Collections.emptyList();
		}

		List<NodeEndpoint> result = new ArrayList<>();
		int index = 1;

		for (String raw : rawEntries) {
			if (raw == null) {
				continue;
			}
			String trimmed = raw.trim();
			if (trimmed.isEmpty()) {
				continue;
			}

			String nome;
			String url;
			int sepIdx = trimmed.indexOf('|');
			if (sepIdx > 0 && sepIdx < trimmed.length() - 1) {
				nome = trimmed.substring(0, sepIdx).trim();
				url = trimmed.substring(sepIdx + 1).trim();
			}
			else {
				url = trimmed;
				nome = "Nó " + String.format("%02d", index);
			}

			url = stripTrailingSlashes(url);
			if (url.isEmpty() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
				continue;
			}

			String id = "no-" + String.format("%02d", index);
			result.add(new NodeEndpoint(id, nome, url));
			index++;
		}

		return result;
	}

	private static String stripTrailingSlashes(String url) {
		String normalized = url;
		while (normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		return normalized;
	}

	public static final class NodeEndpoint {

		private final String id;
		private final String nome;
		private final String baseUrl;

		public NodeEndpoint(String id, String nome, String baseUrl) {
			this.id = id;
			this.nome = nome;
			this.baseUrl = baseUrl;
		}

		public String getId() {
			return id;
		}

		public String getNome() {
			return nome;
		}

		public String getBaseUrl() {
			return baseUrl;
		}

		public String getMetricsEndpointUrl() {
			return baseUrl + "/o/monitoramento-servidor/internal/metrics";
		}

		public String getGcEndpointUrl() {
			return baseUrl + "/o/monitoramento-servidor/internal/gc";
		}

	}

}
