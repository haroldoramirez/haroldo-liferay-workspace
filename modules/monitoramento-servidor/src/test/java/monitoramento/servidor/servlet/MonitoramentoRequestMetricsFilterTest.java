package monitoramento.servidor.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.service.RequestMetricsTracker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MonitoramentoRequestMetricsFilterTest {

	private RequestMetricsTracker tracker;
	private MonitoramentoRequestMetricsFilter filter;

	@BeforeEach
	void setUp() {
		tracker = new RequestMetricsTracker();
		filter = new MonitoramentoRequestMetricsFilter(tracker);
	}

	@Test
	void deveRegistrarRequisicoesNormaisDoPortal() throws Exception {
		HttpServletRequest req = mock(HttpServletRequest.class);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);

		when(req.getRequestURI()).thenReturn("/web/guest/home");
		when(req.getQueryString()).thenReturn(null);
		when(res.getStatus()).thenReturn(200);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
		RequestMetricsTracker.Snapshot snap = tracker.snapshot();
		assertEquals(1L, snap.getTotalRequisicoes());
		assertEquals(0L, snap.getTotalErros());
		assertEquals(0, snap.getEmAndamento());
	}

	@Test
	void deveIgnorarChamadasInternasDoProprioMonitoramento() throws Exception {
		HttpServletRequest reqInternal = mock(HttpServletRequest.class);
		HttpServletRequest reqPolling = mock(HttpServletRequest.class);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);

		when(reqInternal.getRequestURI()).thenReturn("/o/monitoramento-servidor/internal/metrics");
		when(reqPolling.getRequestURI()).thenReturn("/web/guest/monitoramento");
		when(reqPolling.getQueryString()).thenReturn("p_p_resource_id=%2Fmetricas%2Fstatus");

		filter.doFilter(reqInternal, res, chain);
		filter.doFilter(reqPolling, res, chain);

		assertEquals(0L, tracker.snapshot().getTotalRequisicoes());
	}

	@Test
	void deveDecrementarEmAndamentoEContabilizarErroEmCasoDeExcecao() throws Exception {
		HttpServletRequest req = mock(HttpServletRequest.class);
		HttpServletResponse res = mock(HttpServletResponse.class);
		FilterChain chain = mock(FilterChain.class);

		when(req.getRequestURI()).thenReturn("/web/guest/erro");
		doThrow(new ServletException("Boom")).when(chain).doFilter(req, res);

		assertThrows(ServletException.class, () -> filter.doFilter(req, res, chain));

		RequestMetricsTracker.Snapshot snap = tracker.snapshot();
		assertEquals(1L, snap.getTotalRequisicoes());
		assertEquals(1L, snap.getTotalErros());
		assertEquals(0, snap.getEmAndamento());
	}

}
