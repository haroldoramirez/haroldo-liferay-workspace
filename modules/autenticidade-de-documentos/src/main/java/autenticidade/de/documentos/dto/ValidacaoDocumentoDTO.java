package autenticidade.de.documentos.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO que representa o resultado da validação de um documento PDF enviado.
 */
public class ValidacaoDocumentoDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String nomeArquivo;
	private String tipoConteudo;
	private long tamanhoBytes;
	private String hashSha256;

	public ValidacaoDocumentoDTO() {
	}

	public ValidacaoDocumentoDTO(
		String nomeArquivo, String tipoConteudo, long tamanhoBytes,
		String hashSha256) {

		this.nomeArquivo = nomeArquivo;
		this.tipoConteudo = tipoConteudo;
		this.tamanhoBytes = tamanhoBytes;
		this.hashSha256 = hashSha256;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("nomeArquivo", nomeArquivo);
		jsonObject.put("tipoConteudo", tipoConteudo);
		jsonObject.put("tamanhoBytes", tamanhoBytes);
		jsonObject.put("hashSha256", hashSha256);

		return jsonObject;
	}

	public String getNomeArquivo() {
		return nomeArquivo;
	}

	public void setNomeArquivo(String nomeArquivo) {
		this.nomeArquivo = nomeArquivo;
	}

	public String getTipoConteudo() {
		return tipoConteudo;
	}

	public void setTipoConteudo(String tipoConteudo) {
		this.tipoConteudo = tipoConteudo;
	}

	public long getTamanhoBytes() {
		return tamanhoBytes;
	}

	public void setTamanhoBytes(long tamanhoBytes) {
		this.tamanhoBytes = tamanhoBytes;
	}

	public String getHashSha256() {
		return hashSha256;
	}

	public void setHashSha256(String hashSha256) {
		this.hashSha256 = hashSha256;
	}

	@Override
	public String toString() {
		return "ValidacaoDocumentoDTO{" +
			"nomeArquivo='" + nomeArquivo + '\'' +
			", tipoConteudo='" + tipoConteudo + '\'' +
			", tamanhoBytes=" + tamanhoBytes +
			", hashSha256='" + hashSha256 + '\'' +
			'}';
	}

}