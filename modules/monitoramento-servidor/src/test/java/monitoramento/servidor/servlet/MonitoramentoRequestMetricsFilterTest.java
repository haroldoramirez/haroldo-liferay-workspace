package monitoramento.servidor.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.service.RequestMetricsTracker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MonitoramentoRequestMetricsFilterTest {

	private RequestMetricsTracker tracker;
	private MonitoramentoRequestMetricsFilter portalFilter;
	private MonitoramentoWhiteboardMetricsFilter whiteboardFilter;

	@BeforeEach
	void setUp() {
		tracker = new RequestMetricsTracker();
		portalFilter = new MonitoramentoRequestMetricsFilter(tracker);
		whiteboardFilter = new MonitoramentoWhiteboardMetricsFilter(tracker);
	}

	@Test
	void deveRegistrarRequisicoesNormaisDoPortal() throws Exception {
		HttpServletRequest req = mockRequestWithAttributes("/web/guest/home", null);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);
		when(res.getStatus()).thenReturn(200);

		portalFilter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
		RequestMetricsTracker.Snapshot snap = tracker.snapshot();
		assertEquals(1L, snap.getTotalRequisicoes());
		assertEquals(0L, snap.getTotalErros());
		assertEquals(0, snap.getEmAndamento());
	}

	@Test
	void deveRegistrarRequisicoesOsgiWhiteboardSemDuplicarComFiltroDoPortal() throws Exception {
		HttpServletRequest restOnlyReq = mockRequestWithAttributes("/o/headless-delivery/v1.0/sites", null);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain leafChain = mock(FilterChain.class);
		when(res.getStatus()).thenReturn(200);

		// Requisição que passa apenas pelo OSGi HTTP Whiteboard (/o/*)
		whiteboardFilter.doFilter(restOnlyReq, res, leafChain);
		assertEquals(1L, tracker.snapshot().getTotalRequisicoes());

		// Requisição que atravessa tanto o filtro do portal quanto o Whiteboard não deve duplicar
		HttpServletRequest bothReq = mockRequestWithAttributes("/o/api/teste", null);
		FilterChain portalToWhiteboard = (sReq, sRes) -> whiteboardFilter.doFilter(sReq, sRes, leafChain);

		portalFilter.doFilter(bothReq, res, portalToWhiteboard);
		assertEquals(2L, tracker.snapshot().getTotalRequisicoes());
		assertEquals(0, tracker.snapshot().getEmAndamento());
	}

	@Test
	void deveIgnorarChamadasInternasDoProprioMonitoramento() throws Exception {
		HttpServletRequest reqInternal = mockRequestWithAttributes("/o/monitoramento-servidor-node/metrics", null);
		HttpServletRequest reqPolling = mockRequestWithAttributes(
			"/web/guest/monitoramento", "p_p_resource_id=%2Fmetricas%2Fstatus");
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);

		portalFilter.doFilter(reqInternal, res, chain);
		whiteboardFilter.doFilter(reqInternal, res, chain);
		portalFilter.doFilter(reqPolling, res, chain);
		whiteboardFilter.doFilter(reqPolling, res, chain);

		assertEquals(0L, tracker.snapshot().getTotalRequisicoes());
	}

	@Test
	void deveDecrementarEmAndamentoEContabilizarErroEmCasoDeExcecao() throws Exception {
		HttpServletRequest req = mockRequestWithAttributes("/web/guest/erro", null);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);

		doThrow(new ServletException("Boom")).when(chain).doFilter(req, res);

		assertThrows(ServletException.class, () -> portalFilter.doFilter(req, res, chain));

		RequestMetricsTracker.Snapshot snap = tracker.snapshot();
		assertEquals(1L, snap.getTotalRequisicoes());
		assertEquals(1L, snap.getTotalErros());
		assertEquals(0, snap.getEmAndamento());
	}

	private HttpServletRequest mockRequestWithAttributes(String uri, String queryString) {
		HttpServletRequest req = mock(HttpServletRequest.class);
		Map<String, Object> attrs = new HashMap<>();

		when(req.getRequestURI()).thenReturn(uri);
		when(req.getQueryString()).thenReturn(queryString);
		when(req.getAttribute(anyString())).thenAnswer(inv -> attrs.get(inv.getArgument(0)));
		doAnswer(inv -> {
			attrs.put(inv.getArgument(0), inv.getArgument(1));
			return null;
		}).when(req).setAttribute(anyString(), any());

		return req;
	}

}
