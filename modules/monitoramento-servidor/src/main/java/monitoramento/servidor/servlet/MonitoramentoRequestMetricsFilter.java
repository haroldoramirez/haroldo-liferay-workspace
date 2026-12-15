package monitoramento.servidor.servlet;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.BaseFilter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.service.RequestMetricsTracker;

import org.osgi.service.component.annotations.Component;

/**
 * Filtro HTTP nativo do Liferay (BaseFilter) registrado antes do Virtual Host
 * Filter no contexto raiz do portal para contabilizar em tempo real todas as
 * requisições recebidas pelo nó, ignorando chamadas internas de polling do
 * próprio painel de monitoramento e evitando dupla contagem com o filtro OSGi
 * HTTP Whiteboard.
 */
@Component(
	immediate = true,
	property = {
		"before-filter=Virtual Host Filter",
		"dispatcher=REQUEST",
		"servlet-context-name=",
		"servlet-filter-name=Monitoramento Servidor Request Metrics Filter",
		"url-pattern=/*"
	},
	service = Filter.class
)
public class MonitoramentoRequestMetricsFilter extends BaseFilter {

	public static final String ATTR_REQUEST_COUNTED = "monitoramento.servidor.request.counted";

	private static final Log _log = LogFactoryUtil.getLog(MonitoramentoRequestMetricsFilter.class);

	private final RequestMetricsTracker _tracker;

	public MonitoramentoRequestMetricsFilter() {
		this(RequestMetricsTracker.getInstance());
	}

	protected MonitoramentoRequestMetricsFilter(RequestMetricsTracker tracker) {
		_tracker = tracker;
	}

	@Override
	public boolean isFilterEnabled() {
		return true;
	}

	@Override
	public boolean isFilterEnabled(
		HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {

		return !shouldIgnore(httpServletRequest);
	}

	@Override
	protected Log getLog() {
		return _log;
	}

	@Override
	protected void processFilter(
			HttpServletRequest httpRequest, HttpServletResponse httpResponse, FilterChain filterChain)
		throws Exception {

		trackHttpRequest(_tracker, httpRequest, httpResponse, filterChain);
	}

	static void trackHttpRequest(
			RequestMetricsTracker tracker,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse,
			FilterChain filterChain)
		throws Exception {

		if (shouldIgnoreRequest(httpRequest) ||
			Boolean.TRUE.equals(httpRequest.getAttribute(ATTR_REQUEST_COUNTED))) {

			filterChain.doFilter(httpRequest, httpResponse);
			return;
		}

		httpRequest.setAttribute(ATTR_REQUEST_COUNTED, Boolean.TRUE);

		long startNanos = System.nanoTime();
		boolean completedNormally = false;
		tracker.onRequestStart();

		try {
			filterChain.doFilter(httpRequest, httpResponse);
			completedNormally = true;
		}
		finally {
			long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
			int status = completedNormally
				? httpResponse.getStatus()
				: HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
			tracker.onRequestEnd(durationMs, status);
		}
	}

	protected boolean shouldIgnore(HttpServletRequest request) {
		return shouldIgnoreRequest(request);
	}

	static boolean shouldIgnoreRequest(HttpServletRequest request) {
		if (request == null) {
			return true;
		}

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
