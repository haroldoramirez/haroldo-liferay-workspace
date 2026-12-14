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
import java.util.List;

import javax.portlet.PortletContext;
import javax.portlet.PortletSession;
import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.dto.ClusterMetricsDTO.NodeSnapshotDTO;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.service.ClusterHttpMetricsClient;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ObterMetricasServidorMVCResourceCommandTest {

	private ClusterHttpMetricsClient clusterClient;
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
		clusterClient = mock(ClusterHttpMetricsClient.class);
		command = new ObterMetricasServidorMVCResourceCommand(clusterClient);
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
	}

	@Test
	void deveRetornarHttp200ComClusterEMetricasDoServidor() throws Exception {
		PortletSession session = mock(PortletSession.class);
		PortletContext context = mock(PortletContext.class);
		when(resourceRequest.getPortletSession(false)).thenReturn(session);
		when(session.getPortletContext()).thenReturn(context);
		when(context.getServerInfo()).thenReturn("Apache Tomcat/9.0");

		ServerMetricsDTO snapshot = new ServerMetricsDTO();
		snapshot.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		snapshot.getAmbiente().setHostname("node-prod-01");
		snapshot.getRequisicoes().setRequisicoesPorSegundo(24.5);

		NodeSnapshotDTO node = new NodeSnapshotDTO();
		node.setId("no-01");
		node.setNome("Nó 01");
		node.setOnline(true);
		node.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		node.setMetricasJson(snapshot.toJSONObject());

		ClusterMetricsDTO cluster = new ClusterMetricsDTO();
		cluster.setModoCluster(true);
		cluster.setTotalNos(1);
		cluster.setNosOnline(1);
		cluster.setStatusGeral(ServerMetricsDTO.STATUS_SAUDAVEL);
		cluster.setNos(List.of(node));

		when(clusterClient.collectClusterMetrics("Apache Tomcat/9.0")).thenReturn(cluster);

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setProperty("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
		verify(resourceResponse).setProperty("Expires", "0");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertTrue(json.getBoolean("success"));
		assertNotNull(json.getJSONObject("cluster"));
		assertNotNull(json.getJSONObject("metricas"));
		assertTrue(json.getJSONObject("cluster").getBoolean("modoCluster"));
		assertEquals(
			"node-prod-01",
			json.getJSONObject("metricas").getJSONObject("ambiente").getString("hostname"));
		assertEquals(
			24.5,
			json.getJSONObject("metricas").getJSONObject("requisicoes").getDouble("requisicoesPorSegundo"));
	}

	@Test
	void deveRetornarHttp500QuandoColetaFalhar() throws Exception {
		when(clusterClient.collectClusterMetrics(any())).thenThrow(new RuntimeException("Erro JMX"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
		assertFalse(json.getString("message").isEmpty());
	}

}
