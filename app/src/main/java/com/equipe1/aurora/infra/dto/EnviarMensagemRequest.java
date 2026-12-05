package com.equipe1.aurora.infra.dto;

import com.google.gson.annotations.SerializedName;

public class EnviarMensagemRequest {

    @SerializedName("usuarioId")
    private Long usuarioId;

    @SerializedName("contatoId")
    private Long contatoId;

    @SerializedName("circuloId")
    private Long circuloId;

    @SerializedName("texto")
    private String texto;

    @SerializedName("tipoMensagem")
    private String tipoMensagem;

    @SerializedName("urlMidia")
    private String urlMidia;

    @SerializedName("duracaoSegundos")
    private Integer duracaoSegundos;

    public EnviarMensagemRequest() {}

    public EnviarMensagemRequest(Long usuarioId, Long contatoId, String texto, String tipoMensagem) {
        this.usuarioId = usuarioId;
        this.contatoId = contatoId;
        this.texto = texto;
        this.tipoMensagem = tipoMensagem != null ? tipoMensagem : "TEXTO";
    }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public Long getContatoId() { return contatoId; }
    public void setContatoId(Long contatoId) { this.contatoId = contatoId; }

    public Long getCirculoId() { return circuloId; }
    public void setCirculoId(Long circuloId) { this.circuloId = circuloId; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public String getTipoMensagem() { return tipoMensagem; }
    public void setTipoMensagem(String tipoMensagem) { this.tipoMensagem = tipoMensagem; }

    public String getUrlMidia() { return urlMidia; }
    public void setUrlMidia(String urlMidia) { this.urlMidia = urlMidia; }

    public Integer getDuracaoSegundos() { return duracaoSegundos; }
    public void setDuracaoSegundos(Integer duracaoSegundos) { this.duracaoSegundos = duracaoSegundos; }
}
