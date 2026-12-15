package monitoramento.servidor.servlet;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.service.RequestMetricsTracker;

import org.osgi.service.component.annotations.Component;

/**
 * Filtro HTTP OSGi registrado no contexto raiz do portal Liferay para
 * contabilizar em tempo real as requisições recebidas pelo nó, ignorando as
 * chamadas internas do próprio painel de monitoramento.
 */
@Component(
	immediate = true,
	property = {
		"before-filter=Auto Login Filter",
		"dispatcher=REQUEST",
		"servlet-context-name=",
		"servlet-filter-name=Monitoramento Servidor Request Metrics Filter",
		"url-pattern=/*"
	},
	service = Filter.class
)
public class MonitoramentoRequestMetricsFilter implements Filter {

	private final RequestMetricsTracker _tracker;

	public MonitoramentoRequestMetricsFilter() {
		this(RequestMetricsTracker.getInstance());
	}

	protected MonitoramentoRequestMetricsFilter(RequestMetricsTracker tracker) {
		_tracker = tracker;
	}

	@Override
	public void init(FilterConfig filterConfig) {
		// Nenhuma inicialização adicional necessária
	}

	@Override
	public void doFilter(
			ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
		throws IOException, ServletException {

		if (!(servletRequest instanceof HttpServletRequest) ||
			!(servletResponse instanceof HttpServletResponse)) {

			filterChain.doFilter(servletRequest, servletResponse);
			return;
		}

		HttpServletRequest httpRequest = (HttpServletRequest) servletRequest;
		HttpServletResponse httpResponse = (HttpServletResponse) servletResponse;

		if (shouldIgnore(httpRequest)) {
			filterChain.doFilter(servletRequest, servletResponse);
			return;
		}

		long startNanos = System.nanoTime();
		boolean completedNormally = false;
		_tracker.onRequestStart();

		try {
			filterChain.doFilter(servletRequest, servletResponse);
			completedNormally = true;
		}
		finally {
			long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
			int status = completedNormally ? httpResponse.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
			_tracker.onRequestEnd(durationMs, status);
		}
	}

	@Override
	public void destroy() {
		// Nenhum recurso externo a liberar
	}

	protected boolean shouldIgnore(HttpServletRequest request) {
		String uri = request.getRequestURI();
		if (uri != null &&
			(uri.contains("/monitoramento-servidor-node/") ||
				uri.contains("/monitoramento-servidor/internal/"))) {

			return true;
		}

		String query = request.getQueryString();
		if (query != null &&
			(query.contains(MonitoramentoServidorPortletKeys.RESOURCE_OBTER_METRICAS) ||
				query.contains(MonitoramentoServidorPortletKeys.RESOURCE_EXECUTAR_GC) ||
				query.contains("%2Fmetricas%2Fstatus") ||
				query.contains("%2Fmetricas%2Fgc"))) {

			return true;
		}

		return false;
	}

}
