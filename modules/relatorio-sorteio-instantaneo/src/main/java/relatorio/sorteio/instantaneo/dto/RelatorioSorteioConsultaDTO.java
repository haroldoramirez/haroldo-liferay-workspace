package relatorio.sorteio.instantaneo.dto;

import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;

import java.io.Serializable;

/**
 * DTO responsável por transportar os filtros de consulta do relatório de
 * sorteio instantâneo enviados pelo front-end Angular para o backend Liferay.
 */
public class RelatorioSorteioConsultaDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private String codigoCampanha;
	private String dataInicio;
	private String dataFim;

	public RelatorioSorteioConsultaDTO() {
	}

	public RelatorioSorteioConsultaDTO(
		String codigoCampanha, String dataInicio, String dataFim) {

		this.codigoCampanha = codigoCampanha;
		this.dataInicio = dataInicio;
		this.dataFim = dataFim;
	}

	public static RelatorioSorteioConsultaDTO fromJSONObject(
		JSONObject jsonObject) {

		RelatorioSorteioConsultaDTO dto = new RelatorioSorteioConsultaDTO();

		if (jsonObject == null) {
			return dto;
		}

		dto.setCodigoCampanha(
			jsonObject.getString("codigoCampanha", "").trim());
		dto.setDataInicio(jsonObject.getString("dataInicio", "").trim());
		dto.setDataFim(jsonObject.getString("dataFim", "").trim());

		return dto;
	}

	public JSONObject toJSONObject() {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject();

		jsonObject.put("codigoCampanha", codigoCampanha);
		jsonObject.put("dataInicio", dataInicio);
		jsonObject.put("dataFim", dataFim);

		return jsonObject;
	}

	public String getCodigoCampanha() {
		return codigoCampanha;
	}

	public void setCodigoCampanha(String codigoCampanha) {
		this.codigoCampanha = codigoCampanha;
	}

	public String getDataInicio() {
		return dataInicio;
	}

	public void setDataInicio(String dataInicio) {
		this.dataInicio = dataInicio;
	}

	public String getDataFim() {
		return dataFim;
	}

	public void setDataFim(String dataFim) {
		this.dataFim = dataFim;
	}

	@Override
	public String toString() {
		return "RelatorioSorteioConsultaDTO{" +
			"codigoCampanha='" + codigoCampanha + '\'' +
			", dataInicio='" + dataInicio + '\'' +
			", dataFim='" + dataFim + '\'' +
			'}';
	}

}
