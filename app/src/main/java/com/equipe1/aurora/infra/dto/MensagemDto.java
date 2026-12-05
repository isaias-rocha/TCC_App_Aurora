package com.equipe1.aurora.infra.dto;

import com.google.gson.annotations.SerializedName;

public class MensagemDto {

    @SerializedName("idChatTexto")
    private Long idChatTexto;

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

    @SerializedName("statusEnvio")
    private String statusEnvio;

    @SerializedName("dataHora")
    private String dataHora;

    @SerializedName("horaFormatada")
    private String horaFormatada;

    public MensagemDto() {}

    public Long getIdChatTexto() { return idChatTexto; }
    public void setIdChatTexto(Long idChatTexto) { this.idChatTexto = idChatTexto; }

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

    public String getStatusEnvio() { return statusEnvio; }
    public void setStatusEnvio(String statusEnvio) { this.statusEnvio = statusEnvio; }

    public String getDataHora() { return dataHora; }
    public void setDataHora(String dataHora) { this.dataHora = dataHora; }

    public String getHoraFormatada() { return horaFormatada; }
    public void setHoraFormatada(String horaFormatada) { this.horaFormatada = horaFormatada; }
}
