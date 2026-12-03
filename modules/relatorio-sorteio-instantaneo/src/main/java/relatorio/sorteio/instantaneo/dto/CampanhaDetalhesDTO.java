package relatorio.sorteio.instantaneo.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO responsável por transportar os detalhes de uma campanha retornados
 * pela consulta do relatório de sorteio instantâneo.
 */
public class CampanhaDetalhesDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String codigo;
	private String nome;
	private int quantidadeMaximaPremios;
	private int quantidadePremiados;

	public CampanhaDetalhesDTO() {
	}

	public CampanhaDetalhesDTO(
		String codigo, String nome, int quantidadeMaximaPremios,
		int quantidadePremiados) {

		this.codigo = codigo;
		this.nome = nome;
		this.quantidadeMaximaPremios = quantidadeMaximaPremios;
		this.quantidadePremiados = quantidadePremiados;
	}

	public static CampanhaDetalhesDTO fromJSONObject(JSONObject jsonObject) {
		CampanhaDetalhesDTO dto = new CampanhaDetalhesDTO();

		if (jsonObject == null) {
			return dto;
		}

		dto.setCodigo(jsonObject.getString("codigo", "").trim());
		dto.setNome(jsonObject.getString("nome", "").trim());
		dto.setQuantidadeMaximaPremios(
			jsonObject.getInt("quantidadeMaximaPremios", 0));
		dto.setQuantidadePremiados(
			jsonObject.getInt("quantidadePremiados", 0));

		return dto;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("codigo", codigo);
		jsonObject.put("nome", nome);
		jsonObject.put("quantidadeMaximaPremios", quantidadeMaximaPremios);
		jsonObject.put("quantidadePremiados", quantidadePremiados);

		return jsonObject;
	}

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public int getQuantidadeMaximaPremios() {
		return quantidadeMaximaPremios;
	}

	public void setQuantidadeMaximaPremios(int quantidadeMaximaPremios) {
		this.quantidadeMaximaPremios = quantidadeMaximaPremios;
	}

	public int getQuantidadePremiados() {
		return quantidadePremiados;
	}

	public void setQuantidadePremiados(int quantidadePremiados) {
		this.quantidadePremiados = quantidadePremiados;
	}

	@Override
	public String toString() {
		return "CampanhaDetalhesDTO{" +
			"codigo='" + codigo + '\'' +
			", nome='" + nome + '\'' +
			", quantidadeMaximaPremios=" + quantidadeMaximaPremios +
			", quantidadePremiados=" + quantidadePremiados +
			'}';
	}

}
