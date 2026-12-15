package monitoramento.servidor.servlet;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.BaseFilter;

import java.io.IOException;

import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;

import monitoramento.servidor.constants.MonitoramentoServidorPortletKeys;
import monitoramento.servidor.service.RequestMetricsTracker;

import org.osgi.service.component.annotations.Component;

/**
 * Filtro HTTP nativo do Liferay (BaseFilter) registrado antes do Virtual Host
 * Filter no contexto raiz do portal (dispatchers REQUEST e ERROR) para
 * contabilizar requisições e capturar com precisão status HTTP 4xx/5xx (mesmo
 * quando disparados via sendError ou encaminhamento para páginas de erro).
 */
@Component(
	immediate = true,
	property = {
		"before-filter=Virtual Host Filter",
		"dispatcher=REQUEST",
		"dispatcher=ERROR",
		"servlet-context-name=",
		"servlet-filter-name=Monitoramento Servidor Request Metrics Filter",
		"url-pattern=/*",
		"url-pattern=/o/*"
	},
	service = Filter.class
)
public class MonitoramentoRequestMetricsFilter extends BaseFilter {

	public static final String ATTR_REQUEST_COUNTED = "monitoramento.servidor.request.counted";
	public static final String ATTR_ERROR_RECORDED = "monitoramento.servidor.error.recorded";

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

		if (shouldIgnoreRequest(httpRequest)) {
			filterChain.doFilter(httpRequest, httpResponse);
			return;
		}

		boolean isErrorDispatch = isErrorDispatch(httpRequest);
		boolean alreadyCounted = Boolean.TRUE.equals(httpRequest.getAttribute(ATTR_REQUEST_COUNTED));

		if (isErrorDispatch) {
			handleErrorDispatch(tracker, httpRequest, httpResponse, filterChain, alreadyCounted);
			return;
		}

		if (alreadyCounted) {
			filterChain.doFilter(httpRequest, httpResponse);
			return;
		}

		httpRequest.setAttribute(ATTR_REQUEST_COUNTED, Boolean.TRUE);

		StatusCaptureResponseWrapper responseWrapper = new StatusCaptureResponseWrapper(httpResponse);
		long startNanos = System.nanoTime();
		boolean completedNormally = false;
		Throwable capturedError = null;
		tracker.onRequestStart();

		try {
			filterChain.doFilter(httpRequest, responseWrapper);
			completedNormally = true;
		}
		catch (Throwable throwable) {
			capturedError = throwable;
			throw throwable;
		}
		finally {
			long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
			int status = completedNormally
				? responseWrapper.resolveStatus(httpRequest, httpResponse.getStatus())
				: HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
			String errorMessage = resolveErrorMessage(httpRequest, responseWrapper, capturedError);
			String uri = resolveEffectiveUri(httpRequest);

			if (status >= 400) {
				httpRequest.setAttribute(ATTR_ERROR_RECORDED, Boolean.TRUE);
			}

			tracker.onRequestEnd(
				durationMs,
				status,
				httpRequest.getMethod(),
				uri,
				errorMessage);
		}
	}

	private static void handleErrorDispatch(
			RequestMetricsTracker tracker,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse,
			FilterChain filterChain,
			boolean alreadyCounted)
		throws Exception {

		boolean errorAlreadyRecorded =
			Boolean.TRUE.equals(httpRequest.getAttribute(ATTR_ERROR_RECORDED));

		if (errorAlreadyRecorded) {
			filterChain.doFilter(httpRequest, httpResponse);
			return;
		}

		StatusCaptureResponseWrapper responseWrapper = new StatusCaptureResponseWrapper(httpResponse);
		long startNanos = System.nanoTime();
		Throwable capturedError = null;

		try {
			filterChain.doFilter(httpRequest, responseWrapper);
		}
		catch (Throwable throwable) {
			capturedError = throwable;
			throw throwable;
		}
		finally {
			long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
			int status = responseWrapper.resolveStatus(httpRequest, httpResponse.getStatus());
			if (status < 400) {
				status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
			}

			String uri = resolveEffectiveUri(httpRequest);
			String errorMessage = resolveErrorMessage(httpRequest, responseWrapper, capturedError);

			httpRequest.setAttribute(ATTR_ERROR_RECORDED, Boolean.TRUE);

			if (alreadyCounted) {
				tracker.recordErrorOnly(
					durationMs,
					status,
					httpRequest.getMethod(),
					uri,
					errorMessage);
			}
			else {
				httpRequest.setAttribute(ATTR_REQUEST_COUNTED, Boolean.TRUE);
				tracker.onRequestStart();
				tracker.onRequestEnd(
					durationMs,
					status,
					httpRequest.getMethod(),
					uri,
					errorMessage);
			}
		}
	}

	private static boolean isErrorDispatch(HttpServletRequest request) {
		try {
			if (request.getDispatcherType() == DispatcherType.ERROR) {
				return true;
			}
		}
		catch (Exception ignored) {
			// Mocks sem DispatcherType configurado
		}
		return readErrorStatusAttribute(request) >= 400;
	}

	private static int readErrorStatusAttribute(HttpServletRequest request) {
		Object statusAttr = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
		if (statusAttr instanceof Number) {
			return ((Number) statusAttr).intValue();
		}
		if (statusAttr instanceof String) {
			try {
				return Integer.parseInt(((String) statusAttr).trim());
			}
			catch (NumberFormatException ignored) {
				return 0;
			}
		}
		return 0;
	}

	private static String resolveEffectiveUri(HttpServletRequest request) {
		Object errorUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
		if (errorUri instanceof String && !((String) errorUri).trim().isEmpty()) {
			return ((String) errorUri).trim();
		}
		return request.getRequestURI();
	}

	private static String resolveErrorMessage(
		HttpServletRequest request,
		StatusCaptureResponseWrapper wrapper,
		Throwable capturedError) {

		if (capturedError != null) {
			return formatCapturedError(capturedError);
		}

		if (wrapper != null && !wrapper.getCapturedErrorMessage().isEmpty()) {
			return wrapper.getCapturedErrorMessage();
		}

		Object errorException = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
		if (errorException instanceof Throwable) {
			return formatCapturedError((Throwable) errorException);
		}

		Object errorMessage = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
		if (errorMessage instanceof String && !((String) errorMessage).trim().isEmpty()) {
			return ((String) errorMessage).trim();
		}

		return "";
	}

	private static String formatCapturedError(Throwable throwable) {
		if (throwable == null) {
			return "";
		}
		Throwable cause = throwable.getCause() != null ? throwable.getCause() : throwable;
		String simpleName = cause.getClass().getSimpleName();
		String msg = cause.getMessage();
		if (msg == null || msg.trim().isEmpty()) {
			return simpleName;
		}
		return simpleName + ": " + msg.trim();
	}

	protected boolean shouldIgnore(HttpServletRequest request) {
		return shouldIgnoreRequest(request);
	}

	static boolean shouldIgnoreRequest(HttpServletRequest request) {
		if (request == null) {
			return true;
		}

		String uri = resolveEffectiveUri(request);
		if (uri != null &&
			(uri.contains("/monitoramento-servidor-node/") ||
				uri.contains("/monitoramento-servidor/internal/"))) {

			return true;
		}

		String query = request.getQueryString();
		if (query != null &&
			(query.contains(MonitoramentoServidorPortletKeys.RESOURCE_OBTER_METRICAS) ||
				query.contains("%2Fmetricas%2Fstatus"))) {

			return true;
		}

		return false;
	}

	static final class StatusCaptureResponseWrapper extends HttpServletResponseWrapper {

		private int _status = SC_OK;
		private int _lastErrorStatus = 0;
		private String _errorMessage = "";

		StatusCaptureResponseWrapper(HttpServletResponse response) {
			super(response);
		}

		@Override
		public void setStatus(int sc) {
			recordStatus(sc, null);
			super.setStatus(sc);
		}

		@Override
		@SuppressWarnings("deprecation")
		public void setStatus(int sc, String sm) {
			recordStatus(sc, sm);
			super.setStatus(sc, sm);
		}

		@Override
		public void sendError(int sc) throws IOException {
			recordStatus(sc, null);
			super.sendError(sc);
		}

		@Override
		public void sendError(int sc, String msg) throws IOException {
			recordStatus(sc, msg);
			super.sendError(sc, msg);
		}

		@Override
		public void sendRedirect(String location) throws IOException {
			_status = SC_FOUND;
			super.sendRedirect(location);
		}

		@Override
		public void reset() {
			_status = SC_OK;
			super.reset();
		}

		@Override
		public int getStatus() {
			if (_status >= 400) {
				return _status;
			}
			int delegateStatus = super.getStatus();
			return delegateStatus > 0 ? delegateStatus : _status;
		}

		int resolveStatus(HttpServletRequest request, int rawDelegateStatus) {
			if (_status >= 400) {
				return _status;
			}
			if (rawDelegateStatus >= 400) {
				return rawDelegateStatus;
			}
			if (_lastErrorStatus >= 400) {
				return _lastErrorStatus;
			}
			int attrStatus = readErrorStatusAttribute(request);
			if (attrStatus >= 400) {
				return attrStatus;
			}
			return rawDelegateStatus > 0 ? rawDelegateStatus : _status;
		}

		String getCapturedErrorMessage() {
			return _errorMessage;
		}

		private void recordStatus(int sc, String msg) {
			_status = sc;
			if (sc >= 400) {
				_lastErrorStatus = sc;
				if (msg != null && !msg.trim().isEmpty()) {
					_errorMessage = msg.trim();
				}
			}
		}

	}

}
