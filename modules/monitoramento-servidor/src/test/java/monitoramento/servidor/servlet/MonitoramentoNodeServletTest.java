package monitoramento.servidor.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;
import monitoramento.servidor.service.ServerMetricsCollector;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MonitoramentoNodeServletTest {

	private ServerMetricsCollector collector;
	private MonitoramentoServidorConfigurationProvider configProvider;
	private AtomicBoolean gcInvocado;
	private MonitoramentoNodeServlet servlet;
	private HttpServletRequest request;
	private HttpServletResponse response;
	private StringWriter body;

	@BeforeAll
	static void setUpClass() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		collector = mock(ServerMetricsCollector.class);
		configProvider = new MonitoramentoServidorConfigurationProvider();
		configProvider.applyValues(true, null, "segredo-cluster-123", 3000);
		gcInvocado = new AtomicBoolean(false);

		servlet = new MonitoramentoNodeServlet(collector, configProvider) {
			@Override
			protected void requestGarbageCollection() {
				gcInvocado.set(true);
			}
		};

		request = mock(HttpServletRequest.class);
		response = mock(HttpServletResponse.class);
		body = new StringWriter();
		when(response.getWriter()).thenReturn(new PrintWriter(body));
		when(request.getHeader(MonitoramentoSecurityValidator.HEADER_CLUSTER_CLIENT))
			.thenReturn(MonitoramentoSecurityValidator.EXPECTED_CLUSTER_CLIENT);
	}

	@Test
	void deveRetornar403QuandoChamadoSemCabecalhoInternoDoCluster() throws Exception {
		when(request.getHeader(MonitoramentoSecurityValidator.HEADER_CLUSTER_CLIENT)).thenReturn(null);
		when(request.getHeader(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN))
			.thenReturn("segredo-cluster-123");
		when(request.getPathInfo()).thenReturn("/metrics");

		servlet.doGet(request, response);

		verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
		JSONObject json = JSONFactoryUtil.createJSONObject(body.toString());
		assertFalse(json.getBoolean("success"));
	}

	@Test
	void deveRetornar200ComMetricasQuandoTokenECabecalhoForemValidos() throws Exception {
		when(request.getHeader(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN))
			.thenReturn("segredo-cluster-123");
		when(request.getPathInfo()).thenReturn("/metrics");

		ServerMetricsDTO dto = new ServerMetricsDTO();
		dto.getAmbiente().setHostname("node-03");
		when(collector.collect(any())).thenReturn(dto);

		servlet.doGet(request, response);

		verify(response).setStatus(HttpServletResponse.SC_OK);
		JSONObject json = JSONFactoryUtil.createJSONObject(body.toString());
		assertTrue(json.getBoolean("success"));
		assertEquals("node-03", json.getJSONObject("metricas").getJSONObject("ambiente").getString("hostname"));
	}

	@Test
	void deveRetornar401QuandoTokenForInvalido() throws Exception {
		when(request.getHeader(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN))
			.thenReturn("token-errado");
		when(request.getPathInfo()).thenReturn("/metrics");

		servlet.doGet(request, response);

		verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		JSONObject json = JSONFactoryUtil.createJSONObject(body.toString());
		assertFalse(json.getBoolean("success"));
	}

	@Test
	void deveRetornar403QuandoTokenNaoConfiguradoEOrigemNaoForLoopback() throws Exception {
		configProvider.applyValues(true, null, "", 3000);
		when(request.getRemoteAddr()).thenReturn("10.0.0.50");
		when(request.getPathInfo()).thenReturn("/metrics");

		servlet.doGet(request, response);

		verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
	}

	@Test
	void deveExecutarGcNoPostInternoQuandoAutorizado() throws Exception {
		when(request.getHeader(MonitoramentoServidorConfigurationProvider.HEADER_TOKEN))
			.thenReturn("segredo-cluster-123");
		when(request.getPathInfo()).thenReturn("/gc");
		when(collector.getCurrentHeapUsedBytes()).thenReturn(900_000_000L);

		ServerMetricsDTO atualizado = new ServerMetricsDTO();
		atualizado.getMemoria().getHeap().setUsadoBytes(600_000_000L);
		when(collector.collect(any())).thenReturn(atualizado);

		servlet.doPost(request, response);

		assertTrue(gcInvocado.get());
		verify(response).setStatus(HttpServletResponse.SC_OK);
		JSONObject json = JSONFactoryUtil.createJSONObject(body.toString());
		assertTrue(json.getBoolean("success"));
		assertEquals(300_000_000L, json.getLong("memoriaLiberadaBytes"));
	}

}
