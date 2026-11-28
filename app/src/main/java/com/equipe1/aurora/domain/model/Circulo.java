package com.equipe1.aurora.domain.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class Circulo {
    @SerializedName("idCirculo")
    private Long idCirculo;

    @SerializedName("codigoConvite")
    private String codigoConvite;

    @SerializedName("nome")
    private String nome;

    public List<Membro> membros = new ArrayList<>();

    public Circulo() {}

    public Circulo(Long idCirculo, String nome, String codigoConvite, List<Membro> membros) {
        this.idCirculo = idCirculo;
        this.nome = nome;
        this.codigoConvite = codigoConvite;
        this.membros = membros;
    }

    public Circulo(String nome, List<Membro> membros) {
        this(null, nome, null, membros);
    }

    public Long getIdCirculo() { return idCirculo; }
    public String getCodigoConvite() { return codigoConvite; }
    public String getNome() { return nome; }
}