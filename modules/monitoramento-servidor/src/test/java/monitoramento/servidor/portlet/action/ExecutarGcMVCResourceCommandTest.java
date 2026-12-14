package monitoramento.servidor.portlet.action;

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

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import monitoramento.servidor.dto.ServerMetricsDTO;
import monitoramento.servidor.service.ServerMetricsCollector;
import monitoramento.servidor.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExecutarGcMVCResourceCommandTest {

	private ServerMetricsCollector collector;
	private AtomicBoolean gcInvocado;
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
		collector = mock(ServerMetricsCollector.class);
		gcInvocado = new AtomicBoolean(false);
		command = new ExecutarGcMVCResourceCommand(collector) {
			@Override
			protected void requestGarbageCollection() {
				gcInvocado.set(true);
			}
		};
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(new PrintWriter(responseBody));
	}

	@Test
	void deveSolicitarGcERetornarMemoriaLiberada() throws Exception {
		when(collector.getCurrentHeapUsedBytes()).thenReturn(800_000_000L);

		ServerMetricsDTO atualizado = new ServerMetricsDTO();
		atualizado.getMemoria().getHeap().setUsadoBytes(550_000_000L);
		when(collector.collect(any())).thenReturn(atualizado);

		command.doServeResource(resourceRequest, resourceResponse);

		assertTrue(gcInvocado.get());
		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "200");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertTrue(json.getBoolean("success"));
		assertEquals(800_000_000L, json.getLong("heapAntesBytes"));
		assertEquals(550_000_000L, json.getLong("heapDepoisBytes"));
		assertEquals(250_000_000L, json.getLong("memoriaLiberadaBytes"));
	}

	@Test
	void deveRetornarHttp500QuandoFalharAoExecutarGc() throws Exception {
		when(collector.getCurrentHeapUsedBytes()).thenThrow(new RuntimeException("Falha"));

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject json = JSONFactoryUtil.createJSONObject(responseBody.toString());
		assertFalse(json.getBoolean("success"));
	}

}
