package angular.liferay.start.portlet.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO que representa uma Unidade Federativa (Estado) do Brasil.
 */
public class EstadoDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private long id;
	private String sigla;
	private String nome;

	public EstadoDTO() {
	}

	public EstadoDTO(long id, String sigla, String nome) {
		this.id = id;
		this.sigla = sigla;
		this.nome = nome;
	}

	public static EstadoDTO fromIbgeJSONObject(JSONObject jsonObject) {
		EstadoDTO dto = new EstadoDTO();

		if (jsonObject == null) {
			return dto;
		}

		dto.setId(jsonObject.getLong("id"));
		dto.setSigla(jsonObject.getString("sigla", "").trim().toUpperCase());
		dto.setNome(jsonObject.getString("nome", "").trim());

		return dto;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("id", id);
		jsonObject.put("sigla", sigla);
		jsonObject.put("nome", nome);

		return jsonObject;
	}

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getSigla() {
		return sigla;
	}

	public void setSigla(String sigla) {
		this.sigla = sigla;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

}
