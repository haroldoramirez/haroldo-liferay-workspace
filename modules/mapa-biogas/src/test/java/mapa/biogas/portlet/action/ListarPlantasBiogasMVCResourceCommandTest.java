package mapa.biogas.portlet.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.ContentTypes;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

import javax.portlet.ResourceRequest;
import javax.portlet.ResourceResponse;

import mapa.biogas.dto.PlantaBiogasDTO;
import mapa.biogas.service.PlantaBiogasProvider;
import mapa.biogas.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ListarPlantasBiogasMVCResourceCommandTest {

	private ResourceRequest resourceRequest;
	private ResourceResponse resourceResponse;
	private StringWriter responseBody;

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@BeforeEach
	void setUp() throws Exception {
		resourceRequest = mock(ResourceRequest.class);
		resourceResponse = mock(ResourceResponse.class);
		responseBody = new StringWriter();

		when(resourceResponse.getWriter()).thenReturn(
			new PrintWriter(responseBody));
	}

	@Test
	void deveRetornarListaDePlantasEmJsonComStatus200() throws Exception {
		PlantaBiogasProvider mockProvider = mock(PlantaBiogasProvider.class);

		when(mockProvider.listarPlantas()).thenReturn(
			List.of(
				new PlantaBiogasDTO(
					1L, "Usina Biogás Itaipu", -25.4081, -54.5889,
					"BIO-PR-001"),
				new PlantaBiogasDTO(
					2L, "Planta Biogás Paulínia", -22.7611, -47.1544,
					"BIO-SP-002")));

		ListarPlantasBiogasMVCResourceCommand command =
			new ListarPlantasBiogasMVCResourceCommand() {
				@Override
				protected PlantaBiogasProvider getPlantaBiogasProvider() {
					return mockProvider;
				}
			};

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "200");
		verify(resourceResponse).setContentType(ContentTypes.APPLICATION_JSON);

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertTrue(result.getBoolean("success"));
		assertEquals(2, result.getInt("total"));

		JSONArray plantas = result.getJSONArray("plantas");

		assertNotNull(plantas);
		assertEquals(2, plantas.length());
		assertEquals("BIO-PR-001", plantas.getJSONObject(0).getString("codigo"));
		assertEquals(
			"Planta Biogás Paulínia",
			plantas.getJSONObject(1).getString("nome"));
	}

	@Test
	void deveRetornarStatus500QuandoProvedorFalhar() throws Exception {
		PlantaBiogasProvider mockProvider = mock(PlantaBiogasProvider.class);

		when(mockProvider.listarPlantas()).thenThrow(
			new IOException("Falha de leitura"));

		ListarPlantasBiogasMVCResourceCommand command =
			new ListarPlantasBiogasMVCResourceCommand() {
				@Override
				protected PlantaBiogasProvider getPlantaBiogasProvider() {
					return mockProvider;
				}
			};

		command.doServeResource(resourceRequest, resourceResponse);

		verify(resourceResponse).setProperty(
			ResourceResponse.HTTP_STATUS_CODE, "500");

		JSONObject result = JSONFactoryUtil.createJSONObject(
			responseBody.toString());

		assertFalse(result.getBoolean("success"));
		assertTrue(result.getString("message").contains("plantas de biogás"));
	}

}
