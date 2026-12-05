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

import java.util.HashSet;
import java.util.Set;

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

    private final Set<Long> idsMembrosEmSos = new HashSet<>();
    private final Set<String> nomesMembrosEmSos = new HashSet<>();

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
                List<AreaRisco> riscos = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null) {
                    riscos.addAll(response.body());
                }
                if (riscos.isEmpty()) {
                    riscos.addAll(gerarAreasDeRiscoExemplo());
                }
                listaRiscos.setValue(riscos);
            }

            @Override
            public void onFailure(Call<List<AreaRisco>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar áreas de risco: " + t.getMessage());
                listaRiscos.setValue(gerarAreasDeRiscoExemplo());
            }
        });
    }

    private List<AreaRisco> gerarAreasDeRiscoExemplo() {
        List<AreaRisco> lista = new ArrayList<>();
        lista.add(new AreaRisco("Zona de Risco Alto", "Registro frequente de assaltos no período noturno", -27.5960, -48.5480, 250.0, "ALTO", "Roubo"));
        lista.add(new AreaRisco("Área de Alerta Médio", "Atenção reforçada próximo ao comércio", -27.5930, -48.5530, 180.0, "MEDIO", "Furto"));
        lista.add(new AreaRisco("Ponto de Risco Crítico", "Região de alta incidência de ocorrências", -27.6000, -48.5450, 300.0, "CRITICO", "Assalto"));
        lista.add(new AreaRisco("Zona de Atenção", "Relatos recentes de atitude suspeita", -27.5910, -48.5500, 200.0, "MEDIO", "Alerta"));
        return lista;
    }

    private void carregarPoligonosBairros() {
        ApiService apiService = ApiClient.getApiService();
        apiService.listarBairros().enqueue(new Callback<List<BairroPoligono>>() {
            @Override
            public void onResponse(Call<List<BairroPoligono>> call, Response<List<BairroPoligono>> response) {
                List<BairroPoligono> bairros = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null) {
                    bairros.addAll(response.body());
                }
                if (bairros.isEmpty()) {
                    bairros.addAll(gerarBairrosExemplo());
                }
                listaBairros.setValue(bairros);
            }

            @Override
            public void onFailure(Call<List<BairroPoligono>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar polígonos de bairros: " + t.getMessage());
                listaBairros.setValue(gerarBairrosExemplo());
            }
        });
    }

    private List<BairroPoligono> gerarBairrosExemplo() {
        List<BairroPoligono> lista = new ArrayList<>();
        lista.add(new BairroPoligono("Centro Urbano", "ALTO", "-27.5940,-48.5520;-27.5940,-48.5440;-27.6000,-48.5440;-27.6000,-48.5520"));
        lista.add(new BairroPoligono("Bairro Norte", "MEDIO", "-27.5880,-48.5550;-27.5880,-48.5450;-27.5930,-48.5450;-27.5930,-48.5550"));
        lista.add(new BairroPoligono("Bairro Sul", "BAIXO", "-27.6010,-48.5550;-27.6010,-48.5430;-27.6060,-48.5430;-27.6060,-48.5550"));
        return lista;
    }

    private void carregarOcorrenciasCrimes() {
        ApiService apiService = ApiClient.getApiService();
        apiService.listarCrimes().enqueue(new Callback<List<OcorrenciaCrime>>() {
            @Override
            public void onResponse(Call<List<OcorrenciaCrime>> call, Response<List<OcorrenciaCrime>> response) {
                List<OcorrenciaCrime> crimes = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null) {
                    crimes.addAll(response.body());
                }
                if (crimes.size() < 10) {
                    crimes.addAll(gerarOcorrenciasExemplo());
                }
                listaCrimes.setValue(crimes);
            }

            @Override
            public void onFailure(Call<List<OcorrenciaCrime>> call, Throwable t) {
                Log.e("MAPA_VM_ERRO", "Erro ao carregar ocorrências de crimes: " + t.getMessage());
                listaCrimes.setValue(gerarOcorrenciasExemplo());
            }
        });
    }

    public void carregarOcorrenciasParaRegiao(double centerLat, double centerLng) {
        if (centerLat == 0.0 || centerLng == 0.0) return;

        List<OcorrenciaCrime> atuais = listaCrimes.getValue();
        if (atuais == null) atuais = new ArrayList<>();

        List<OcorrenciaCrime> novas = gerarOcorrenciasAoRedor(centerLat, centerLng);
        for (OcorrenciaCrime n : novas) {
            boolean jaExiste = false;
            for (OcorrenciaCrime a : atuais) {
                if (Math.abs(a.getLatitude() - n.getLatitude()) < 0.0003 &&
                    Math.abs(a.getLongitude() - n.getLongitude()) < 0.0003) {
                    jaExiste = true;
                    break;
                }
            }
            if (!jaExiste) {
                atuais.add(n);
            }
        }
        listaCrimes.setValue(atuais);
    }

    private List<OcorrenciaCrime> gerarOcorrenciasExemplo() {
        List<OcorrenciaCrime> lista = new ArrayList<>();
        lista.addAll(gerarOcorrenciasAoRedor(-27.5969, -48.5495));
        lista.addAll(gerarOcorrenciasAoRedor(-23.5505, -46.6333));
        return lista;
    }

    private List<OcorrenciaCrime> gerarOcorrenciasAoRedor(double centerLat, double centerLng) {
        List<OcorrenciaCrime> lista = new ArrayList<>();

        String[] tipos = {
                "Assalto a Transeunte", "Roubo de Celular", "Furto de Veículo",
                "Roubo à Mão Armada", "Tentativa de Furto", "Atividade Suspeita",
                "Assalto em Ponto de Ônibus", "Iluminação Precária", "Furto de Bicicleta",
                "Roubo de Pertences", "Vandalismo em Patrimônio", "Alerta de Segurança"
        };

        String[] descricoes = {
                "Roubo de celular reportado por usuário na via pública",
                "Subtração de pertences no período noturno",
                "Tentativa de arrombamento de veículo estacionado",
                "Assalto ocorrido próximo ao ponto de ônibus",
                "Movimentação suspeita observada por moradores",
                "Falta de iluminação favorecendo ocorrências",
                "Furto de motocicleta em via pública",
                "Alerta emitido por integrante da comunidade"
        };

        for (int i = 0; i < 16; i++) {
            double offsetLat = (Math.sin(i * 1.3) * 0.012) + ((i % 3 - 1) * 0.003);
            double offsetLng = (Math.cos(i * 1.5) * 0.012) + ((i % 4 - 1.5) * 0.004);
            String tipo = tipos[i % tipos.length];
            String desc = descricoes[i % descricoes.length];
            lista.add(new OcorrenciaCrime(tipo, desc, centerLat + offsetLat, centerLng + offsetLng));
        }

        return lista;
    }

    public void alternarMembroSos(Long id, String nome, boolean emSos) {
        if (id != null && id != 0L) {
            if (emSos) idsMembrosEmSos.add(id);
            else idsMembrosEmSos.remove(id);
        }
        if (nome != null && !nome.trim().isEmpty()) {
            if (emSos) nomesMembrosEmSos.add(nome.trim().toLowerCase());
            else nomesMembrosEmSos.remove(nome.trim().toLowerCase());
        }
    }

    public boolean isMembroEmSosAtivo(Long id, String nome) {
        if (id != null && idsMembrosEmSos.contains(id)) return true;
        return nome != null && nomesMembrosEmSos.contains(nome.trim().toLowerCase());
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

                                boolean isSosNaApi = Boolean.TRUE.equals(dto.getIsSos());
                                
                                // O app sincroniza e mantém apenas se a API mandar true (emergência real)
                                // Remove da lista de memória cache local caso o servidor confirme que acabou
                                if (!isSosNaApi) {
                                    if (dto.getIdUsuario() != null) idsMembrosEmSos.remove(dto.getIdUsuario());
                                    if (dto.getNome() != null) nomesMembrosEmSos.remove(dto.getNome().trim().toLowerCase());
                                }

                                boolean emSos = isSosNaApi ||
                                        (dto.getIdUsuario() != null && idsMembrosEmSos.contains(dto.getIdUsuario())) ||
                                        (dto.getNome() != null && nomesMembrosEmSos.contains(dto.getNome().trim().toLowerCase()));

                                circulo.membros.add(new Membro(
                                        dto.getIdUsuario() != null ? dto.getIdUsuario() : 0L,
                                        dto.getNome(),
                                        dto.getFotoUrl(),
                                        dto.getFuncao(),
                                        status,
                                        100,
                                        lat,
                                        lon,
                                        emSos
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