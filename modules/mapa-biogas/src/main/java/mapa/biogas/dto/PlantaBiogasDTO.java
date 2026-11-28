package mapa.biogas.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

/**
 * Representa uma planta de biogás no contrato da API:
 * id, nome, latitude, longitude e codigo.
 */
public class PlantaBiogasDTO {

	private final long _id;
	private final String _nome;
	private final double _latitude;
	private final double _longitude;
	private final String _codigo;

	public PlantaBiogasDTO(
		long id, String nome, double latitude, double longitude, String codigo) {

		_id = id;
		_nome = nome != null ? nome.trim() : "";
		_latitude = latitude;
		_longitude = longitude;
		_codigo = codigo != null ? codigo.trim() : "";
	}

	public static PlantaBiogasDTO fromJSONObject(JSONObject jsonObject) {
		return new PlantaBiogasDTO(
			jsonObject.getLong("id"),
			jsonObject.getString("nome", ""),
			jsonObject.getDouble("latitude"),
			jsonObject.getDouble("longitude"),
			jsonObject.getString("codigo", ""));
	}

	public long getId() {
		return _id;
	}

	public String getNome() {
		return _nome;
	}

	public double getLatitude() {
		return _latitude;
	}

	public double getLongitude() {
		return _longitude;
	}

	public String getCodigo() {
		return _codigo;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("id", _id);
		jsonObject.put("nome", _nome);
		jsonObject.put("latitude", _latitude);
		jsonObject.put("longitude", _longitude);
		jsonObject.put("codigo", _codigo);

		return jsonObject;
	}

}
