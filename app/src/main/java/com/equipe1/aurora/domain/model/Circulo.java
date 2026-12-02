package com.equipe1.aurora.domain.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Circulo {
    public List<Membro> membros;
    @SerializedName("idCirculo")
    private Long idCirculo;

    @SerializedName("codigoConvite")
    private String codigoConvite;

    @SerializedName("nome")
    public String nome;

    public Long getIdCirculo() { return idCirculo; }
    public String getCodigoConvite() { return codigoConvite; }
    public String getNome() { return nome; }
}