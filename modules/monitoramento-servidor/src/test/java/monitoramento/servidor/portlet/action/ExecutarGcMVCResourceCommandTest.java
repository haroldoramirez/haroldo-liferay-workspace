package monitoramento.servidor.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;
import javax.servlet.http.HttpServletResponse;

import monitoramento.servidor.dto.ClusterMetricsDTO;
import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.security.MonitoramentoSecurityValidator;
import monitoramento.servidor.security.MonitoramentoSecurityValidator.ValidationResult;
import monitoramento.servidor.service.ClusterHttpMetricsClient;
import monitoramento.servidor.service.ClusterHttpMetricsClient.GcExecutionResult;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExecutarGcMVCResourceCommandTest {

	private ClusterHttpMetricsClient clusterClient;
	private MonitoramentoSecurityValidator securityValidator;
	private ExecutarGcMVCResourceCommand command;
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
		securityValidator = mock(MonitoramentoSecurityValidator.class);
		command = new ExecutarGcMVCResourceCommand(clusterClient, securityValidator);
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
		when(securityValidator.validateResourceRequest(any(), eq(true)))
			.thenReturn(ValidationResult.allowed());
	}

	@Test
	void deveBloquearCom401QuandoNaoAutenticado() throws Exception {
		when(securityValidator.validateResourceRequest(any(), eq(true)))
			.thenReturn(ValidationResult.denied(HttpServletResponse.SC_UNAUTHORIZED, "Não autenticado"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "401");
		verifyNoInteractions(clusterClient);

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
	}

	@Test
	void deveSolicitarGcNoNoAlvoERetornarMemoriaLiberada() throws Exception {
		when(resourceRequest.getPortletInputStream()).thenReturn(
			new ByteArrayInputStream("{\"nodeId\":\"no-04\"}".getBytes(StandardCharsets.UTF_8)));

		ServerMetricsDTO atualizado = new ServerMetricsDTO();
		atualizado.getMemoria().getHeap().setUsadoBytes(550_000_000L);

		when(clusterClient.executeGcOnNode(eq("no-04"), any())).thenReturn(
			GcExecutionResult.success(
				"no-04",
				"Nó 04",
				"GC concluído no Nó 04.",
				800_000_000L,
				550_000_000L,
				250_000_000L,
				atualizado.toJSONObject()));
		when(clusterClient.collectClusterMetrics(any())).thenReturn(new ClusterMetricsDTO());

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertTrue(json.getBoolean("success"));
		assertEquals("no-04", json.getString("nodeId"));
		assertEquals("Nó 04", json.getString("nodeNome"));
		assertEquals(800_000_000L, json.getLong("heapAntesBytes"));
		assertEquals(550_000_000L, json.getLong("heapDepoisBytes"));
		assertEquals(250_000_000L, json.getLong("memoriaLiberadaBytes"));
	}

	@Test
	void deveRetornarHttp502QuandoNoRemotoFalharNoGc() throws Exception {
		when(resourceRequest.getPortletInputStream()).thenReturn(null);
		when(clusterClient.executeGcOnNode(any(), any())).thenReturn(
			GcExecutionResult.error("Nó offline"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "502");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
		assertEquals("Nó offline", json.getString("message"));
	}

	@Test
	void deveRetornarHttp500QuandoOcorrerExcecaoInesperada() throws Exception {
		when(clusterClient.executeGcOnNode(any(), any())).thenThrow(new RuntimeException("Falha"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
	}

}
