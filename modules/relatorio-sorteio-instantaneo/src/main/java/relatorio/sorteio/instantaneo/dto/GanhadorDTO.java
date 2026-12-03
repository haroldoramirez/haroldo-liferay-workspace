package relatorio.sorteio.instantaneo.dto;

import java.io.Serializable;

/**
 * DTO que representa um ganhador listado no relatório XLSX do sorteio instantâneo.
 */
public class GanhadorDTO implements Serializable {

	private static final long serialVersionUID = 1L;

	private int ordem;
	private String codigoCampanha;
	private String nomeGanhador;
	private String cpf;
	private String email;
	private String premio;
	private String numeroSorte;
	private String dataPremiacao;
	private String statusEntrega;

	public GanhadorDTO() {
	}

	public GanhadorDTO(
		int ordem, String codigoCampanha, String nomeGanhador, String cpf,
		String email, String premio, String numeroSorte, String dataPremiacao,
		String statusEntrega) {

		this.ordem = ordem;
		this.codigoCampanha = codigoCampanha;
		this.nomeGanhador = nomeGanhador;
		this.cpf = cpf;
		this.email = email;
		this.premio = premio;
		this.numeroSorte = numeroSorte;
		this.dataPremiacao = dataPremiacao;
		this.statusEntrega = statusEntrega;
	}

	public int getOrdem() {
		return ordem;
	}

	public void setOrdem(int ordem) {
		this.ordem = ordem;
	}

	public String getCodigoCampanha() {
		return codigoCampanha;
	}

	public void setCodigoCampanha(String codigoCampanha) {
		this.codigoCampanha = codigoCampanha;
	}

	public String getNomeGanhador() {
		return nomeGanhador;
	}

	public void setNomeGanhador(String nomeGanhador) {
		this.nomeGanhador = nomeGanhador;
	}

	public String getCpf() {
		return cpf;
	}

	public void setCpf(String cpf) {
		this.cpf = cpf;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPremio() {
		return premio;
	}

	public void setPremio(String premio) {
		this.premio = premio;
	}

	public String getNumeroSorte() {
		return numeroSorte;
	}

	public void setNumeroSorte(String numeroSorte) {
		this.numeroSorte = numeroSorte;
	}

	public String getDataPremiacao() {
		return dataPremiacao;
	}

	public void setDataPremiacao(String dataPremiacao) {
		this.dataPremiacao = dataPremiacao;
	}

	public String getStatusEntrega() {
		return statusEntrega;
	}

	public void setStatusEntrega(String statusEntrega) {
		this.statusEntrega = statusEntrega;
	}

}
