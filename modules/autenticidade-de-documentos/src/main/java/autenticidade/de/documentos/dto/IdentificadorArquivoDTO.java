package autenticidade.de.documentos.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO que transporta os dados do formulário "Identificador do Arquivo"
 * (Código Verificador e Código CRC).
 */
public class IdentificadorArquivoDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String codigoVerificador;
	private String codigoCrc;

	public IdentificadorArquivoDTO() {
	}

	public IdentificadorArquivoDTO(
		String codigoVerificador, String codigoCrc) {

		this.codigoVerificador = codigoVerificador;
		this.codigoCrc = codigoCrc;
	}

	public static IdentificadorArquivoDTO fromJSONObject(
		JSONObject jsonObject) {

		IdentificadorArquivoDTO dto = new IdentificadorArquivoDTO();

		if (jsonObject == null) {
			return dto;
		}

		dto.setCodigoVerificador(
			jsonObject.getString("codigoVerificador", "").trim());
		dto.setCodigoCrc(jsonObject.getString("codigoCrc", "").trim());

		return dto;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("codigoVerificador", codigoVerificador);
		jsonObject.put("codigoCrc", codigoCrc);

		return jsonObject;
	}

	public String getCodigoVerificador() {
		return codigoVerificador;
	}

	public void setCodigoVerificador(String codigoVerificador) {
		this.codigoVerificador = codigoVerificador;
	}

	public String getCodigoCrc() {
		return codigoCrc;
	}

	public void setCodigoCrc(String codigoCrc) {
		this.codigoCrc = codigoCrc;
	}

	@Override
	public String toString() {
		return "IdentificadorArquivoDTO{" +
			"codigoVerificador='" + codigoVerificador + '\'' +
			", codigoCrc='" + codigoCrc + '\'' +
			'}';
	}

}