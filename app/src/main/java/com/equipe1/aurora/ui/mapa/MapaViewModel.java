package com.equipe1.aurora.ui.mapa;

// ============================================================================================
// ARQUIVO: MapaViewModel.java
// CAMADA: Apresentação (ViewModel - MVVM)
// FUNÇÃO: Gerencia e encapsula os estados da interface do mapa (pontos selecionados, dispositivo
// ESP32, navegação, círculos familiares) e orquestra a comunicação assíncrona via Retrofit com
// os serviços de camadas de segurança e localização, reexpondo os resultados como LiveData.
// ============================================================================================

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.equipe1.aurora.domain.model.AreaRisco;
import com.equipe1.aurora.domain.model.BairroPoligono;
import com.equipe1.aurora.domain.model.Circulo;
import com.equipe1.aurora.domain.model.Membro;
import com.equipe1.aurora.domain.model.MembroMapaDTO;
import com.equipe1.aurora.domain.model.OcorrenciaCrime;
import com.equipe1.aurora.rede.api.ApiClient;
import com.equipe1.aurora.rede.api.ApiService;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaViewModel extends ViewModel {

    // =========================================================================
    // 1. ESTADOS DO MAPA, NAVEGAÇÃO, CÍRCULOS E ESP32 (LIVEDATA)
    // =========================================================================

    private final MutableLiveData<GeoPoint> pontoSelecionado = new MutableLiveData<>();
    private final MutableLiveData<GeoPoint> pontoEsp32 = new MutableLiveData<>();
    private final MutableLiveData<List<Circulo>> listaCirculos = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> estaNavegando = new MutableLiveData<>(false);

    // =========================================================================
    // 2. ESTADOS DAS CAMADAS DE SEGURANÇA E RISCO (LIVEDATA)
    // =========================================================================

    private final MutableLiveData<List<AreaRisco>> listaRiscos = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<BairroPoligono>> listaBairros = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<OcorrenciaCrime>> listaCrimes = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> exibirAreasRisco = new MutableLiveData<>(true);
    private final MutableLiveData<String> mensagemErro = new MutableLiveData<>();

    // =========================================================================
    // 3. GETTERS E SETTERS DAS VARIÁVEIS DE ESTADO
    // =========================================================================

    public LiveData<GeoPoint> getPontoSelecionado() { return pontoSelecionado; }
    public void setPontoSelecionado(GeoPoint ponto) { pontoSelecionado.setValue(ponto); }

    public LiveData<GeoPoint> getPontoEsp32() { return pontoEsp32; }
    public void setPontoEsp32(GeoPoint ponto) { pontoEsp32.setValue(ponto); }

    public LiveData<List<Circulo>> getListaCirculos() { return listaCirculos; }
    public void setListaCirculos(List<Circulo> circulos) { listaCirculos.setValue(circulos); }

    public LiveData<Boolean> getEstaNavegando() { return estaNavegando; }
    public void setEstaNavegando(boolean navegando) { estaNavegando.setValue(navegando); }

    public LiveData<List<AreaRisco>> getListaRiscos() { return listaRiscos; }
    public LiveData<List<BairroPoligono>> getListaBairros() { return listaBairros; }
    public LiveData<List<OcorrenciaCrime>> getListaCrimes() { return listaCrimes; }

    public LiveData<Boolean> getExibirAreasRisco() { return exibirAreasRisco; }
    public void alternarExibicaoRiscos() {
        Boolean atual = exibirAreasRisco.getValue();
        exibirAreasRisco.setValue(atual == null || !atual);
    }

    public LiveData<String> getMensagemErro() { return mensagemErro; }

    // =========================================================================
    // 4. REQUISIÇÕES DAS CAMADAS DE RISCO (RETROFIT)
    // =========================================================================

    public void carregarTodasAsCamadasDeRisco() {
        carregarAreasDeRisco();
        carregarPoligonosBairros();
        carregarOcorrenciasCrimes();
    }

    private void carregarAreasDeRisco() {
        ApiService apiService = ApiClient.getApiService();
        apiService.listarRiscos().enqueue(new Callback<List<AreaRisco>>() {
            @Override
            public void onResponse(Call<List<AreaRisco>> call, Response<List<AreaRisco>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listaRiscos.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<AreaRisco>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar áreas de risco: " + t.getMessage());
            }
        });
    }

    private void carregarPoligonosBairros() {
        ApiService apiService = ApiClient.getApiService();
        apiService.listarBairros().enqueue(new Callback<List<BairroPoligono>>() {
            @Override
            public void onResponse(Call<List<BairroPoligono>> call, Response<List<BairroPoligono>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listaBairros.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<BairroPoligono>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar polígonos de bairros: " + t.getMessage());
            }
        });
    }

    private void carregarOcorrenciasCrimes() {
        ApiService apiService = ApiClient.getApiService();
        apiService.listarCrimes().enqueue(new Callback<List<OcorrenciaCrime>>() {
            @Override
            public void onResponse(Call<List<OcorrenciaCrime>> call, Response<List<OcorrenciaCrime>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listaCrimes.setValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<OcorrenciaCrime>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar ocorrências de crimes: " + t.getMessage());
            }
        });
    }

    // =========================================================================
    // 5. REQUISIÇÕES DE CÍRCULOS FAMILIARES E LOCALIZAÇÃO EM TEMPO REAL
    // =========================================================================

    public void carregarCirculosEMembros(Long usuarioId) {
        ApiClient.getApiService().listarMembrosCirculos(usuarioId)
                .enqueue(new Callback<List<MembroMapaDTO>>() {
                    @Override
                    public void onResponse(Call<List<MembroMapaDTO>> call, Response<List<MembroMapaDTO>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Map<String, Circulo> agrupado = new LinkedHashMap<>();

                            for (MembroMapaDTO dto : response.body()) {
                                String chave = dto.getIdCirculo() != null
                                        ? String.valueOf(dto.getIdCirculo())
                                        : (dto.getNomeCirculo() != null ? dto.getNomeCirculo() : "Meu Círculo");

                                Circulo circulo = agrupado.get(chave);
                                if (circulo == null) {
                                    String nomeC = dto.getNomeCirculo() != null ? dto.getNomeCirculo() : "Meu Círculo";
                                    circulo = new Circulo(dto.getIdCirculo(), nomeC, dto.getCodigoConvite(), new ArrayList<>());
                                    agrupado.put(chave, circulo);
                                }

                                double lat = dto.getLatitude() != null ? dto.getLatitude() : 0.0;
                                double lon = dto.getLongitude() != null ? dto.getLongitude() : 0.0;
                                String status = (lat != 0.0 && lon != 0.0)
                                        ? "Atualizado: " + (dto.getUltimaAtualizacao() != null ? dto.getUltimaAtualizacao().replace("T", " ") : "agora")
                                        : "Sem localização recente";

                                circulo.membros.add(new Membro(
                                        dto.getIdUsuario() != null ? dto.getIdUsuario() : 0L,
                                        dto.getNome(),
                                        dto.getFotoUrl(),
                                        dto.getFuncao(),
                                        status,
                                        100,
                                        lat,
                                        lon
                                ));
                            }

                            listaCirculos.setValue(new ArrayList<>(agrupado.values()));
                        }
                    }

                    @Override
                    public void onFailure(Call<List<MembroMapaDTO>> call, Throwable t) {
                        Log.e("MAPA_VM_CIRCULOS", "Erro ao carregar círculos: " + t.getMessage());
                        mensagemErro.setValue("Erro ao carregar círculos: " + t.getMessage());
                    }
                });
    }

    public void enviarPosicaoAtual(Long usuarioId, double lat, double lon, boolean emSos) {
        ApiClient.getApiService().enviarLocalizacao(usuarioId, lat, lon, emSos)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        // Localização salva no histórico do Spring Boot
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Log.e("MAPA_VM_GPS", "Falha ao enviar GPS: " + t.getMessage());
                    }
                });
    }
}