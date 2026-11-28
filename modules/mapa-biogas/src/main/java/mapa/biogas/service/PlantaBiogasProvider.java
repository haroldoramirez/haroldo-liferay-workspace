package mapa.biogas.service;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import mapa.biogas.dto.PlantaBiogasDTO;

/**
 * Provedor da lista de plantas de biogás.
 * Atualmente carrega a lista JSON embutida (data/plantas-biogas.json);
 * futuramente basta substituir esta leitura pela integração HTTP com a API externa.
 */
public class PlantaBiogasProvider {

	private static final String _DEFAULT_RESOURCE_PATH =
		"data/plantas-biogas.json";

	private final String _resourcePath;

	public PlantaBiogasProvider() {
		this(_DEFAULT_RESOURCE_PATH);
	}

	public PlantaBiogasProvider(String resourcePath) {
		_resourcePath = resourcePath;
	}

	public List<PlantaBiogasDTO> listarPlantas()
		throws IOException, JSONException {

		String jsonContent = readResource(_resourcePath);
		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(jsonContent);
		List<PlantaBiogasDTO> plantas = new ArrayList<>(jsonArray.length());

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject item = jsonArray.getJSONObject(i);

			if (item != null) {
				plantas.add(PlantaBiogasDTO.fromJSONObject(item));
			}
		}

		return plantas;
	}

	protected String readResource(String path) throws IOException {
		ClassLoader classLoader = PlantaBiogasProvider.class.getClassLoader();

		try (InputStream inputStream = classLoader.getResourceAsStream(path)) {
			if (inputStream == null) {
				throw new IOException(
					"Arquivo JSON de plantas de biogás não encontrado: " + path);
			}

			StringBuilder sb = new StringBuilder();

			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

				String line;

				while ((line = reader.readLine()) != null) {
					sb.append(line).append('\n');
				}
			}

			return sb.toString();
		}
	}

}
