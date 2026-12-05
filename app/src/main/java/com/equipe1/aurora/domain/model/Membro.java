package com.equipe1.aurora.domain.model;

public class Membro {
    public final Long idUsuario;
    public final String nome;
    public final String fotoUrl;
    public final String funcao; // "ADMIN" ou "MEMBRO"
    public final String status;
    public final int bateria;
    public final double lat, lon;
    public boolean isSos;

    public Membro(String nome, String status, int bateria, double lat, double lon) {
        this(0L, nome, null, "MEMBRO", status, bateria, lat, lon, false);
    }

    public Membro(Long idUsuario, String nome, String fotoUrl, String funcao, String status, int bateria, double lat, double lon) {
        this(idUsuario, nome, fotoUrl, funcao, status, bateria, lat, lon, false);
    }

    public Membro(Long idUsuario, String nome, String fotoUrl, String funcao, String status, int bateria, double lat, double lon, boolean isSos) {
        this.idUsuario = idUsuario;
        this.nome = nome;
        this.fotoUrl = fotoUrl;
        this.funcao = funcao != null ? funcao : "MEMBRO";
        this.status = status;
        this.bateria = bateria;
        this.lat = lat;
        this.lon = lon;
        this.isSos = isSos;
    }

    public String iniciais() {
        if (nome == null || nome.trim().isEmpty()) return "?";
        String[] p = nome.trim().split("\\s+");
        String a = p[0].substring(0, 1);
        String b = p.length > 1 ? p[p.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }
}