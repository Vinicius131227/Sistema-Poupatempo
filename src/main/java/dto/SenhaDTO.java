package dto;

public class SenhaDTO {

    private int id;
    private String codigo;
    private String servicoNome;
    private Integer guicheNumero;
    private boolean prioritaria;
    private String status;
    private int rechamadas;
    private int pessoasFrente;
    private String dtEmissao;
    private String dtChamada;
    private String dtInicio;
    private String dtTermino;
    private long dtEmissaoEpochMs;
    private long tempoEsperaSegundos;
    private boolean prioridadePorTempo;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getServicoNome() {
        return servicoNome;
    }

    public void setServicoNome(String servicoNome) {
        this.servicoNome = servicoNome;
    }

    public Integer getGuicheNumero() {
        return guicheNumero;
    }

    public void setGuicheNumero(Integer guicheNumero) {
        this.guicheNumero = guicheNumero;
    }

    public boolean isPrioritaria() {
        return prioritaria;
    }

    public void setPrioritaria(boolean prioritaria) {
        this.prioritaria = prioritaria;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRechamadas() {
        return rechamadas;
    }

    public void setRechamadas(int rechamadas) {
        this.rechamadas = rechamadas;
    }

    public int getPessoasFrente() {
        return pessoasFrente;
    }

    public void setPessoasFrente(int pessoasFrente) {
        this.pessoasFrente = pessoasFrente;
    }

    public String getDtEmissao() {
        return dtEmissao;
    }

    public void setDtEmissao(String dtEmissao) {
        this.dtEmissao = dtEmissao;
    }

    public String getDtChamada() {
        return dtChamada;
    }

    public void setDtChamada(String dtChamada) {
        this.dtChamada = dtChamada;
    }

    public String getDtInicio() {
        return dtInicio;
    }

    public void setDtInicio(String dtInicio) {
        this.dtInicio = dtInicio;
    }

    public String getDtTermino() {
        return dtTermino;
    }

    public void setDtTermino(String dtTermino) {
        this.dtTermino = dtTermino;
    }

    public long getDtEmissaoEpochMs() {
        return dtEmissaoEpochMs;
    }

    public void setDtEmissaoEpochMs(long dtEmissaoEpochMs) {
        this.dtEmissaoEpochMs = dtEmissaoEpochMs;
    }

    public long getTempoEsperaSegundos() {
        return tempoEsperaSegundos;
    }

    public void setTempoEsperaSegundos(long tempoEsperaSegundos) {
        this.tempoEsperaSegundos = tempoEsperaSegundos;
    }

    public boolean isPrioridadePorTempo() {
        return prioridadePorTempo;
    }

    public void setPrioridadePorTempo(boolean prioridadePorTempo) {
        this.prioridadePorTempo = prioridadePorTempo;
    }
}