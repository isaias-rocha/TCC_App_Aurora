package com.equipe1.aurora.infra.dto;

import com.google.gson.annotations.SerializedName;

public class TelemetriaDispositivoDto {

    @SerializedName("usuarioId")
    private Long usuarioId;

    @SerializedName("macAddress")
    private String macAddress;

    @SerializedName("nome")
    private String nome;

    @SerializedName("latitude")
    private Double latitude;

    @SerializedName("longitude")
    private Double longitude;

    @SerializedName("bateria")
    private Integer bateria;

    @SerializedName("sos")
    private boolean sos;

    public TelemetriaDispositivoDto() {}

    public TelemetriaDispositivoDto(Long usuarioId, String macAddress, String nome,
                                    Double latitude, Double longitude, Integer bateria, boolean sos) {
        this.usuarioId = usuarioId;
        this.macAddress = macAddress;
        this.nome = nome;
        this.latitude = latitude;
        this.longitude = longitude;
        this.bateria = bateria;
        this.sos = sos;
    }

    // Getters e Setters
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Integer getBateria() { return bateria; }
    public void setBateria(Integer bateria) { this.bateria = bateria; }

    public boolean isSos() { return sos; }
    public void setSos(boolean sos) { this.sos = sos; }
}
