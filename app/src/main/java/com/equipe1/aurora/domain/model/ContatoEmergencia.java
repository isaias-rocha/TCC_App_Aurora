package com.equipe1.aurora.domain.model;

import com.google.gson.annotations.SerializedName;

public class ContatoEmergencia {

    @SerializedName("idContato")
    private Long idContato;

    @SerializedName("nome")
    private String nome;

    @SerializedName("parentesco")
    private String parentesco;

    @SerializedName("telefone")
    private String telefone;

    @SerializedName("sos")
    private boolean isSos;

    public Long getIdContato() { return idContato; }
    public String getNome() { return nome; }
    public String getParentesco() { return parentesco; }
    public String getTelefone() { return telefone; }
    public boolean isSos() { return isSos; }
}