package angular.liferay.start.portlet.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO responsável por transportar os dados do formulário de cadastro
 * enviados pelo front-end Angular para o backend do portlet Liferay.
 */
public class CadastroDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String nomeRazaoSocial;
	private String telefone;
	private String cpfCnpj;
	private String dataNascimento;

	public CadastroDTO() {
	}

	public CadastroDTO(
		String nomeRazaoSocial, String telefone, String cpfCnpj,
		String dataNascimento) {

		this.nomeRazaoSocial = nomeRazaoSocial;
		this.telefone = telefone;
		this.cpfCnpj = cpfCnpj;
		this.dataNascimento = dataNascimento;
	}

	public static CadastroDTO fromJSONObject(JSONObject jsonObject) {
		CadastroDTO dto = new CadastroDTO();

		if (jsonObject == null) {
			return dto;
		}

		dto.setNomeRazaoSocial(jsonObject.getString("nomeRazaoSocial", "").trim());
		dto.setTelefone(jsonObject.getString("telefone", "").replaceAll("\\D", ""));
		dto.setCpfCnpj(jsonObject.getString("cpfCnpj", "").replaceAll("\\D", ""));
		dto.setDataNascimento(jsonObject.getString("dataNascimento", "").trim());

		return dto;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("nomeRazaoSocial", nomeRazaoSocial);
		jsonObject.put("telefone", telefone);
		jsonObject.put("cpfCnpj", cpfCnpj);
		jsonObject.put("dataNascimento", dataNascimento);

		return jsonObject;
	}

	public String getNomeRazaoSocial() {
		return nomeRazaoSocial;
	}

	public void setNomeRazaoSocial(String nomeRazaoSocial) {
		this.nomeRazaoSocial = nomeRazaoSocial;
	}

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}

	public String getCpfCnpj() {
		return cpfCnpj;
	}

	public void setCpfCnpj(String cpfCnpj) {
		this.cpfCnpj = cpfCnpj;
	}

	public String getDataNascimento() {
		return dataNascimento;
	}

	public void setDataNascimento(String dataNascimento) {
		this.dataNascimento = dataNascimento;
	}

	@Override
	public String toString() {
		return "CadastroDTO{" +
			"nomeRazaoSocial='" + nomeRazaoSocial + '\'' +
			", telefone='" + telefone + '\'' +
			", cpfCnpj='" + cpfCnpj + '\'' +
			", dataNascimento='" + dataNascimento + '\'' +
			'}';
	}

}
