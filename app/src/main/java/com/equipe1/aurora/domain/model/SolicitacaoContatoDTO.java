package com.equipe1.aurora.domain.model;

import com.google.gson.annotations.SerializedName;

public class SolicitacaoContatoDTO {
    @SerializedName("idSolicitacao")
    private Long idSolicitacao;

    @SerializedName("remetenteId")
    private Long remetenteId;

    @SerializedName("nomeRemetente")
    private String nomeRemetente;

    @SerializedName("emailRemetente")
    private String emailRemetente;

    @SerializedName("telefoneRemetente")
    private String telefoneRemetente;

    @SerializedName("fotoRemetente")
    private String fotoRemetente;

    @SerializedName("status")
    private String status;

    public Long getIdSolicitacao() { return idSolicitacao; }
    public Long getRemetenteId() { return remetenteId; }
    public String getNomeRemetente() { return nomeRemetente; }
    public String getEmailRemetente() { return emailRemetente; }
    public String getTelefoneRemetente() { return telefoneRemetente; }
    public String getFotoRemetente() { return fotoRemetente; }
    public String getStatus() { return status; }
}
