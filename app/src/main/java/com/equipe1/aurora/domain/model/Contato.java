package com.equipe1.aurora.domain.model;

import com.google.gson.annotations.SerializedName;

public class Contato {

    @SerializedName(value = "id", alternate = {"idContato", "contatoId"})
    private Long id;

    @SerializedName(value = "nome", alternate = {"nomeContato", "nome_contato"})
    private String nome;

    @SerializedName(value = "telefone", alternate = {"telefoneContato", "celular"})
    private String telefone;

    @SerializedName("parentesco")
    private String parentesco;

    @SerializedName(value = "urlFoto", alternate = {"fotoUrl", "foto", "foto_url"})
    private String urlFoto;

    @SerializedName("isSos")
    private boolean isSos;

    @SerializedName("usuarioId")
    private Long usuarioId;

    // Construtor vazio necessário para o Retrofit/Gson
    public Contato() {}

    public Contato(Long id, String nome, String telefone, boolean isSos) {
        this.id = id;
        this.nome = nome;
        this.telefone = telefone;
        this.isSos = isSos;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getParentesco() { return parentesco; }
    public void setParentesco(String parentesco) { this.parentesco = parentesco; }

    public String getUrlFoto() { return urlFoto; }
    public void setUrlFoto(String urlFoto) { this.urlFoto = urlFoto; }

    public boolean isSos() { return isSos; }
    public void setSos(boolean sos) { isSos = sos; }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
}