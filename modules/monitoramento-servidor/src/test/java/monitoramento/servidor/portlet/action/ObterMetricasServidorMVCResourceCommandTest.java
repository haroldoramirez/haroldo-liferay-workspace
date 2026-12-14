package monitoramento.servidor.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.PrintWriter;
import java.io.StringWriter;

import javax.portlet.PortletContext;
import javax.portlet.PortletSession;
import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.service.ServerMetricsCollector;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ObterMetricasServidorMVCResourceCommandTest {

	private ServerMetricsCollector collector;
	private ObterMetricasServidorMVCResourceCommand command;
	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpClass() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		collector = mock(ServerMetricsCollector.class);
		command = new ObterMetricasServidorMVCResourceCommand(collector);
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
	}

	@Test
	void deveRetornarHttp200ComMetricasDoServidor() throws Exception {
		PortletSession session = mock(PortletSession.class);
		PortletContext context = mock(PortletContext.class);
		when(resourceRequest.getPortletSession(false)).thenReturn(session);
		when(session.getPortletContext()).thenReturn(context);
		when(context.getServerInfo()).thenReturn("Apache Tomcat/9.0");

		ServerMetricsDTO snapshot = new ServerMetricsDTO();
		snapshot.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		snapshot.getAmbiente().setHostname("node-prod-01");
		when(collector.collect("Apache Tomcat/9.0")).thenReturn(snapshot);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setProperty("Cache-Control", "no-store, no-cache, must-revalidate");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertTrue(json.getBoolean("success"));
		assertNotNull(json.getJSONObject("metricas"));
		assertEquals("SAUDAVEL", json.getJSONObject("metricas").getString("statusGeral"));
		assertEquals(
			"node-prod-01",
			json.getJSONObject("metricas").getJSONObject("ambiente").getString("hostname"));
	}

	@Test
	void deveRetornarHttp500QuandoColetaFalhar() throws Exception {
		when(collector.collect(any())).thenThrow(new RuntimeException("Erro JMX"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
		assertFalse(json.getString("message").isEmpty());
	}

}
