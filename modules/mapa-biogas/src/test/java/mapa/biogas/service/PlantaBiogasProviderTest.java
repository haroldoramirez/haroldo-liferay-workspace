package mapa.biogas.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import mapa.biogas.dto.PlantaBiogasDTO;
import mapa.biogas.testutil.InMemoryJSONFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlantaBiogasProviderTest {

	@BeforeAll
	static void setUpJsonFactory() {
		InMemoryJSONFactory.register();
	}

	@Test
	void deveCarregarListaDePlantasDoArquivoJsonPadrao() throws Exception {
		PlantaBiogasProvider provider = new PlantaBiogasProvider();

		List<PlantaBiogasDTO> plantas = provider.listarPlantas();

		assertFalse(plantas.isEmpty());
		assertTrue(plantas.size() >= 10);

		PlantaBiogasDTO primeira = plantas.get(0);

		assertTrue(primeira.getId() > 0);
		assertFalse(primeira.getNome().isBlank());
		assertFalse(primeira.getCodigo().isBlank());
		assertTrue(primeira.getLatitude() < 10 && primeira.getLatitude() > -40);
		assertTrue(
			primeira.getLongitude() < -30 && primeira.getLongitude() > -80);
	}

	@Test
	void deveLancarIOExceptionQuandoArquivoJsonNaoExistir() {
		PlantaBiogasProvider provider = new PlantaBiogasProvider(
			"data/arquivo-inexistente.json");

		assertThrows(IOException.class, provider::listarPlantas);
	}

}
