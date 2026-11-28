package com.equipe1.aurora.ui.mapa;

// ============================================================================================
// ARQUIVO: MapaFragment.java
// CAMADA: Apresentação (View - MVVM)
// FUNÇÃO: Fragmento responsável pela renderização do mapa interativo (OSMDroid), tratamento das
//         interações de interface via ViewBinding (pesquisa de locais, aplicação de filtros,
//         desenho de rotas OSRM, camadas de segurança e círculos familiares) e observação
//         reativa dos estados expostos pelo MapaViewModel.
// ============================================================================================

// --- IMPORTS DO SISTEMA E ANDROID ---
import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

// --- IMPORTS DE JETPACK, ARQUITETURA E RECYCLERVIEW ---
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.transition.AutoTransition;
import androidx.transition.TransitionManager;

// --- IMPORTS DAS CLASSES DO PROJETO AURORA ---
import com.equipe1.aurora.databinding.FragmentMapaBinding;
import com.equipe1.aurora.domain.model.AreaRisco;
import com.equipe1.aurora.domain.model.BairroPoligono;
import com.equipe1.aurora.domain.model.Circulo;
import com.equipe1.aurora.domain.model.Membro;
import com.equipe1.aurora.domain.model.OcorrenciaCrime;
import com.equipe1.aurora.rede.api.ApiClient;
import com.equipe1.aurora.ui.circulos.MembroAdapter;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

// --- IMPORTS DO MAPA (OSMDROID) E JSON ---
import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaFragment extends Fragment {

    // =========================================================================
    // 1. GERENCIAMENTO DE BINDING, VIEWMODEL E ESTRUTURAS DO MAPA
    // =========================================================================
    private FragmentMapaBinding vinculacaoLayout;
    private MapaViewModel viewModel;
    private MapView mapa;
    private Long usuarioIdLogado = -1L;
    private String usuarioNomeLogado = "Eu";
    private String usuarioFotoUrlLogado = "";
    private long ultimoEnvioGpsMs = 0L;

    // Marcador de posição atual (GPS) e marcador de destino selecionado
    private MyLocationNewOverlay marcadorMinhaLocalizacao;
    private Marker marcadorDestinoSelecionado;

    // Coleções para armazenamento das camadas (overlays) desenhadas no mapa
    private final List<Polyline> linhasDesenhadasDaRota = new ArrayList<>();
    private final List<JSONObject> listaDadosRotasJson = new ArrayList<>();
    private final List<Overlay> camadasRiscosList = new ArrayList<>();
    private final List<Marker> marcadoresMembros = new ArrayList<>();

    // Estado da navegação em tempo real e painel inferior
    private boolean estaNavegandoAtivamente = false;
    private BottomSheetBehavior<View> comportamentoPainelInferior;

    // Executores assíncronos e controle da thread principal
    private ExecutorService executor;
    private final Handler handlerPrincipal = new Handler(Looper.getMainLooper());
    private long idRequisicaoEndereco = 0;

    // Callback para o botão voltar do dispositivo
    private OnBackPressedCallback voltarParaCirculosCallback;

    // Adaptador e coleção para lista de círculos e contatos
    private MembroAdapter adaptadorMembros;
    private final List<Circulo> listaCirculos = new ArrayList<>();
    private Circulo circuloSelecionadoAtual;
    private final Runnable atualizadorCirculosRunnable = new Runnable() {
        @Override
        public void run() {
            if (isAdded() && usuarioIdLogado != -1L && viewModel != null) {
                viewModel.carregarCirculosEMembros(usuarioIdLogado);
                handlerPrincipal.postDelayed(this, 5000L); // Atualiza membros no mapa a cada 5s
            }
        }
    };

    // Estado do filtro ativo
    private enum TipoFiltro { NENHUM, ROTAS, CIRCULOS }
    private TipoFiltro filtroAtivo = TipoFiltro.NENHUM;

    // Gerenciador do contrato de permissões de localização em tempo de execução
    private final ActivityResultLauncher<String[]> lancadorDePermissaoLocalizacao =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                Boolean permissaoPrecisa = resultado.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean permissaoAproximada = resultado.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);

                if ((permissaoPrecisa != null && permissaoPrecisa) || (permissaoAproximada != null && permissaoAproximada)) {
                    ativarLocalizacaoUsuario();
                    Toast.makeText(getContext(), "Permissão de localização concedida.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Permissão de localização negada.", Toast.LENGTH_SHORT).show();
                }
            });

    // =========================================================================
    // 2. CICLO DE VIDA DO FRAGMENT
    // =========================================================================

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inicializa configurações do OSMDroid
        Configuration.getInstance().load(requireContext(), PreferenceManager.getDefaultSharedPreferences(requireContext()));
        Configuration.getInstance().setUserAgentValue(requireContext().getPackageName());

        // Vincula o ViewModel no escopo da Activity para compartilhamento de dados
        viewModel = new ViewModelProvider(requireActivity()).get(MapaViewModel.class);
        executor = Executors.newSingleThreadExecutor();

        // Inflação via ViewBinding
        vinculacaoLayout = FragmentMapaBinding.inflate(inflater, container, false);
        View raiz = vinculacaoLayout.getRoot();
        mapa = vinculacaoLayout.map;

        // Recupera ID, Nome e Foto do usuário logado
        SharedPreferences prefs = requireActivity().getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        usuarioIdLogado = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));
        usuarioNomeLogado = prefs.getString("usuarioNome_logado", "Eu");
        usuarioFotoUrlLogado = prefs.getString("usuarioFotoUrl_logado", "");

        // Configuração inicial do BottomSheetBehavior (Painel inferior)
        comportamentoPainelInferior = BottomSheetBehavior.from(vinculacaoLayout.bottomSheet);
        comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);

        // Registro do callback do botão Voltar
        voltarParaCirculosCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                voltarParaCirculos();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), voltarParaCirculosCallback);

        // Configuração básica do motor do mapa
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(17.0);

        // Inicialização de componentes, ouvintes e observadores
        configurarCliqueNoMapa();
        configurarOuvinteBarraPesquisa();
        configurarOuvintesBotoes();
        configurarCirculos();
        configurarAcessibilidade();

        configurarObservadoresViewModel();
        processarArgumentosEsp32();
        processarArgumentosSos();
        processarBuscaRecebida();
        checarPermissoesELocalizar();

        // Solicita o carregamento inicial das camadas de risco e círculos
        viewModel.carregarTodasAsCamadasDeRisco();
        if (usuarioIdLogado != -1L) {
            viewModel.carregarCirculosEMembros(usuarioIdLogado);
        }

        return raiz;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapa != null) mapa.onResume();
        if (marcadorMinhaLocalizacao != null) marcadorMinhaLocalizacao.enableMyLocation();
        if (usuarioIdLogado != -1L && viewModel != null) {
            handlerPrincipal.removeCallbacks(atualizadorCirculosRunnable);
            handlerPrincipal.post(atualizadorCirculosRunnable);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        handlerPrincipal.removeCallbacks(atualizadorCirculosRunnable);
        if (mapa != null) mapa.onPause();
        if (marcadorMinhaLocalizacao != null) marcadorMinhaLocalizacao.disableMyLocation();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Liberação de recursos para prevenção de vazamento de memória
        if (executor != null && !executor.isShutdown()) executor.shutdownNow();
        if (marcadorMinhaLocalizacao != null) marcadorMinhaLocalizacao.disableMyLocation();
        if (mapa != null) mapa.onDetach();
        vinculacaoLayout = null;
    }

    // =========================================================================
    // 3. CONFIGURAÇÃO DOS OBSERVADORES DO VIEWMODEL (MVVM)
    // =========================================================================

    private void configurarObservadoresViewModel() {
        // Observa coordenadas transmitidas pelo rastreador ESP32
        viewModel.getPontoEsp32().observe(getViewLifecycleOwner(), pontoEsp32 -> {
            if (pontoEsp32 != null && mapa != null) {
                if (marcadorMinhaLocalizacao != null) {
                    marcadorMinhaLocalizacao.disableFollowLocation();
                }
                selecionarLocalEsp32(pontoEsp32);
            }
        });

        // Observa atualização dos círculos e membros vindos do Spring Boot
        viewModel.getListaCirculos().observe(getViewLifecycleOwner(), circulos -> {
            listaCirculos.clear();
            if (circulos != null) {
                listaCirculos.addAll(circulos);
            }
            renderizarChipsCirculos();
        });

        // Observa atualização das listas de camadas de risco
        viewModel.getListaRiscos().observe(getViewLifecycleOwner(), this::desenharAreasDeRisco);
        viewModel.getListaBairros().observe(getViewLifecycleOwner(), this::desenharPoligonosBairros);
        viewModel.getListaCrimes().observe(getViewLifecycleOwner(), this::desenharOcorrenciasCrimes);

        // Observa alternância de visibilidade das camadas de segurança
        viewModel.getExibirAreasRisco().observe(getViewLifecycleOwner(), visivel -> {
            if (visivel) {
                vinculacaoLayout.btnAlternarRiscos.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), android.R.color.holo_red_dark));
                viewModel.carregarTodasAsCamadasDeRisco();
            } else {
                vinculacaoLayout.btnAlternarRiscos.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), android.R.color.darker_gray));
                limparCamadasDeRiscoDoMapa();
            }
        });
    }

    // =========================================================================
    // 4. INTEGRAÇÃO E NAVEGAÇÃO VIA DISPOSITIVO ESP32
    // =========================================================================

    private void processarArgumentosEsp32() {
        if (getArguments() != null && getArguments().containsKey("LATITUDE_ESP32")) {
            double lat = getArguments().getDouble("LATITUDE_ESP32", 0.0);
            double lng = getArguments().getDouble("LONGITUDE_ESP32", 0.0);

            if (lat != 0.0 && lng != 0.0) {
                GeoPoint pontoEsp32 = new GeoPoint(lat, lng);
                viewModel.setPontoEsp32(pontoEsp32);
            }
        }
    }

    private void selecionarLocalEsp32(GeoPoint pontoEsp32) {
        estaNavegandoAtivamente = false;
        viewModel.setEstaNavegando(false);

        limparLinhasDesenhadasNoMapa();
        adicionarOuMoverMarcadorDeDestino(pontoEsp32);

        if (marcadorDestinoSelecionado != null) {
            marcadorDestinoSelecionado.setTitle("Localizador Aurora ESP32");
        }

        mostrarModoLocal();
        obterEnderecoGeocodificado(pontoEsp32);
        executarCalculoDeRota();

        vinculacaoLayout.tvNomeDoLocal.setText("Dispositivo Aurora (ESP32)");
        comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    private void processarArgumentosSos() {
        if (getArguments() != null && getArguments().containsKey("LATITUDE_SOS")) {
            double lat = getArguments().getDouble("LATITUDE_SOS", 0.0);
            double lon = getArguments().getDouble("LONGITUDE_SOS", 0.0);
            String nomeSos = getArguments().getString("NOME_SOS", "Contato em Emergência");

            if (lat != 0.0 && lon != 0.0 && mapa != null) {
                if (marcadorMinhaLocalizacao != null) {
                    marcadorMinhaLocalizacao.disableFollowLocation();
                }
                GeoPoint pontoSos = new GeoPoint(lat, lon);
                limparLinhasDesenhadasNoMapa();
                adicionarOuMoverMarcadorDeDestino(pontoSos);

                if (marcadorDestinoSelecionado != null) {
                    marcadorDestinoSelecionado.setTitle("🚨 SOS: " + nomeSos);
                }

                mostrarModoLocal();
                obterEnderecoGeocodificado(pontoSos);
                executarCalculoDeRota();
                vinculacaoLayout.tvNomeDoLocal.setText("🚨 EMERGÊNCIA SOS: " + nomeSos);
                comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    // =========================================================================
    // 5. OUVINTES DE EVENTOS, BOTÕES E FILTROS DA INTERFACE
    // =========================================================================

    private void configurarOuvintesBotoes() {
        // Centraliza a câmera no GPS
        vinculacaoLayout.btnMinhaLocalizacao.setOnClickListener(v -> centralizarNaLocalizacaoAtual());

        // Inicia o cálculo da rota
        vinculacaoLayout.btnNavigate.setOnClickListener(v -> executarCalculoDeRota());

        // Retorna ao painel de círculos
        vinculacaoLayout.btnVoltarCirculos.setOnClickListener(v -> voltarParaCirculos());

        // Alterna a exibição das áreas de risco
        vinculacaoLayout.btnAlternarRiscos.setOnClickListener(v -> viewModel.alternarExibicaoRiscos());

        // Controle do menu de subfiltros
        vinculacaoLayout.btnFiltro.setOnClickListener(v -> {
            TransitionManager.beginDelayedTransition(vinculacaoLayout.scrollFiltros, new AutoTransition());
            if (vinculacaoLayout.layoutOpcoesFiltro.getVisibility() == View.VISIBLE) {
                vinculacaoLayout.layoutOpcoesFiltro.setVisibility(View.GONE);
            } else {
                vinculacaoLayout.layoutOpcoesFiltro.setVisibility(View.VISIBLE);
            }
        });

        // Ações dos subfiltros
        vinculacaoLayout.btnFiltroRotas.setOnClickListener(v -> aplicarFiltro(TipoFiltro.ROTAS));
        vinculacaoLayout.btnFiltroCirculos.setOnClickListener(v -> aplicarFiltro(TipoFiltro.CIRCULOS));
        vinculacaoLayout.btnLimparFiltro.setOnClickListener(v -> limparFiltros());
    }

    private void aplicarFiltro(TipoFiltro novoFiltro) {
        this.filtroAtivo = novoFiltro;
        atualizarEstadoVisualFiltros();

        switch (novoFiltro) {
            case ROTAS:
                Toast.makeText(getContext(), "Filtro: Rotas ativado", Toast.LENGTH_SHORT).show();
                break;

            case CIRCULOS:
                Toast.makeText(getContext(), "Filtro: Círculos ativado", Toast.LENGTH_SHORT).show();
                break;

            default:
                break;
        }

        recolherMenuFiltros();
    }

    private void limparFiltros() {
        this.filtroAtivo = TipoFiltro.NENHUM;
        atualizarEstadoVisualFiltros();
        Toast.makeText(getContext(), "Filtros limpos", Toast.LENGTH_SHORT).show();
        recolherMenuFiltros();
    }

    private void atualizarEstadoVisualFiltros() {
        if (getContext() == null || vinculacaoLayout == null) return;

        int colorPrimary = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorPrimaryFixed, Color.BLUE);
        int colorOnPrimary = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnPrimary, Color.WHITE);
        int colorOnSurface = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurface, Color.BLACK);
        int colorOutline = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOutline, Color.GRAY);

        boolean temFiltroAtivo = (filtroAtivo != TipoFiltro.NENHUM);

        if (temFiltroAtivo) {
            vinculacaoLayout.btnFiltro.setTextColor(colorPrimary);
            vinculacaoLayout.btnFiltro.setIconTint(ColorStateList.valueOf(colorPrimary));
            vinculacaoLayout.btnLimparFiltro.setVisibility(View.VISIBLE);
        } else {
            vinculacaoLayout.btnFiltro.setTextColor(colorOnSurface);
            vinculacaoLayout.btnFiltro.setIconTint(ColorStateList.valueOf(colorOnSurface));
            vinculacaoLayout.btnLimparFiltro.setVisibility(View.GONE);
        }

        estilarSubfiltro(vinculacaoLayout.btnFiltroRotas, filtroAtivo == TipoFiltro.ROTAS, colorPrimary, colorOnPrimary, colorOnSurface, colorOutline);
        estilarSubfiltro(vinculacaoLayout.btnFiltroCirculos, filtroAtivo == TipoFiltro.CIRCULOS, colorPrimary, colorOnPrimary, colorOnSurface, colorOutline);
    }

    private void estilarSubfiltro(MaterialButton btn, boolean ativo, int colorPrimary, int colorOnPrimary, int colorOnSurface, int colorOutline) {
        if (btn == null) return;

        if (ativo) {
            btn.setBackgroundColor(colorPrimary);
            btn.setTextColor(colorOnPrimary);
            btn.setStrokeWidth(0);
        } else {
            btn.setBackgroundColor(Color.TRANSPARENT);
            btn.setTextColor(colorOnSurface);
            btn.setStrokeWidth((int) (1 * getResources().getDisplayMetrics().density));
            btn.setStrokeColor(ColorStateList.valueOf(colorOutline));
        }
    }

    private void recolherMenuFiltros() {
        if (vinculacaoLayout != null && vinculacaoLayout.layoutOpcoesFiltro.getVisibility() == View.VISIBLE) {
            TransitionManager.beginDelayedTransition(vinculacaoLayout.scrollFiltros, new AutoTransition());
            vinculacaoLayout.layoutOpcoesFiltro.setVisibility(View.GONE);
        }
    }

    private void configurarCliqueNoMapa() {
        MapEventsReceiver receptorEventosMapa = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint pontoTocado) {
                selecionarLocal(pontoTocado);
                return true;
            }
            @Override
            public boolean longPressHelper(GeoPoint pontoTocado) {
                return false;
            }
        };
        mapa.getOverlays().add(new MapEventsOverlay(receptorEventosMapa));
    }

    private void selecionarLocal(GeoPoint ponto) {
        estaNavegandoAtivamente = false;
        viewModel.setEstaNavegando(false);
        viewModel.setPontoSelecionado(ponto);

        limparLinhasDesenhadasNoMapa();

        if (marcadorMinhaLocalizacao != null) {
            marcadorMinhaLocalizacao.disableFollowLocation();
        }

        adicionarOuMoverMarcadorDeDestino(ponto);
        mostrarModoLocal();
        obterEnderecoGeocodificado(ponto);
        executarCalculoDeRota();

        comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    private void configurarOuvinteBarraPesquisa() {
        vinculacaoLayout.etPesquisa.setOnEditorActionListener((view, acaoId, evento) -> {
            if (acaoId == EditorInfo.IME_ACTION_SEARCH || (evento != null && evento.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                buscarLocalizacaoPeloTexto(vinculacaoLayout.etPesquisa.getText().toString());
                return true;
            }
            return false;
        });
    }

    // =========================================================================
    // 6. CONTROLE DO PAINEL INFERIOR (BOTTOM SHEET)
    // =========================================================================

    private void mostrarModoLocal() {
        vinculacaoLayout.layoutCirculos.setVisibility(View.GONE);
        vinculacaoLayout.layoutLocal.setVisibility(View.VISIBLE);
        vinculacaoLayout.tvDistanciaTempo.setText("Calculando rota...");
        voltarParaCirculosCallback.setEnabled(true);
    }

    private void voltarParaCirculos() {
        estaNavegandoAtivamente = false;
        viewModel.setEstaNavegando(false);
        idRequisicaoEndereco++;
        voltarParaCirculosCallback.setEnabled(false);
        limparLinhasDesenhadasNoMapa();

        if (marcadorDestinoSelecionado != null) {
            mapa.getOverlays().remove(marcadorDestinoSelecionado);
            marcadorDestinoSelecionado = null;
            mapa.invalidate();
        }

        vinculacaoLayout.layoutLocal.setVisibility(View.GONE);
        vinculacaoLayout.layoutCirculos.setVisibility(View.VISIBLE);
        comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    // =========================================================================
    // 7. CÍRCULOS DE CONTATOS E MEMBROS
    // =========================================================================

    private void configurarCirculos() {
        adaptadorMembros = new MembroAdapter(membro -> {
            if (membro.lat == 0.0 && membro.lon == 0.0) {
                Toast.makeText(getContext(), "Este membro ainda não compartilhou localização.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (marcadorMinhaLocalizacao != null) marcadorMinhaLocalizacao.disableFollowLocation();
            mapa.getController().animateTo(new GeoPoint(membro.lat, membro.lon));
            mapa.getController().setZoom(17.5);
            comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        });
        vinculacaoLayout.rvMembros.setLayoutManager(new LinearLayoutManager(requireContext()));
        vinculacaoLayout.rvMembros.setAdapter(adaptadorMembros);

        // "+ Novo círculo" abre apenas Criar / Entrar com código
        vinculacaoLayout.chipNovoCirculo.setOnClickListener(v -> abrirDialogOpcoesCirculo());

        // "Gerenciar" abre exclusivamente a janela de gerenciamento do círculo selecionado
        vinculacaoLayout.btnGerenciarCirculos.setOnClickListener(v -> abrirJanelaGerenciarCirculo());

        vinculacaoLayout.chipGroupCirculos.setOnCheckedStateChangeListener((grupo, ids) -> {
            if (ids.isEmpty()) return;
            Chip chip = grupo.findViewById(ids.get(0));
            if (chip != null && chip.getTag() instanceof Circulo) {
                selecionarCirculo((Circulo) chip.getTag());
            }
        });

        renderizarChipsCirculos();
    }

    private void renderizarChipsCirculos() {
        if (vinculacaoLayout == null || getContext() == null) return;

        Long idAnterior = (circuloSelecionadoAtual != null) ? circuloSelecionadoAtual.getIdCirculo() : null;
        vinculacaoLayout.chipGroupCirculos.removeAllViews();

        float densidade = getResources().getDisplayMetrics().density;
        Chip chipParaSelecionar = null;

        for (Circulo c : listaCirculos) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(c.getNome());
            chip.setCheckable(true);
            chip.setTag(c);
            chip.setMinHeight((int) (48 * densidade));

            vinculacaoLayout.chipGroupCirculos.addView(chip);
            if (chipParaSelecionar == null || (idAnterior != null && idAnterior.equals(c.getIdCirculo()))) {
                chipParaSelecionar = chip;
            }
        }

        if (chipParaSelecionar != null) {
            chipParaSelecionar.setChecked(true);
        } else {
            circuloSelecionadoAtual = null;
            adaptadorMembros.submit(new ArrayList<>());
            vinculacaoLayout.tvCirculoVazio.setVisibility(View.VISIBLE);
        }
    }

    private void abrirDialogOpcoesCirculo() {
        if (getContext() == null || usuarioIdLogado == -1L) {
            Toast.makeText(getContext(), "Usuário não identificado.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] opcoes = {"Criar novo Círculo Familiar", "Entrar com Código de Convite"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Círculos Familiares")
                .setItems(opcoes, (dialog, which) -> {
                    if (which == 0) abrirDialogCriarCirculo();
                    else abrirDialogEntrarCirculo();
                })
                .show();
    }

    private void copiarCodigoParaAreaDeTransferencia(String codigo) {
        if (getContext() == null || codigo == null || codigo.isEmpty()) return;
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Código do Círculo Aurora", codigo));
            Toast.makeText(getContext(), "Código " + codigo + " copiado!", Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirJanelaGerenciarCirculo() {
        if (getContext() == null || usuarioIdLogado == -1L) return;

        if (circuloSelecionadoAtual == null) {
            Toast.makeText(getContext(), "Crie ou entre em um círculo primeiro pelo botão '+ Novo círculo'.", Toast.LENGTH_SHORT).show();
            return;
        }

        final Circulo circulo = circuloSelecionadoAtual;
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);

        boolean souAdmin = false;
        for (Membro m : circulo.membros) {
            if (usuarioIdLogado.equals(m.idUsuario) && "ADMIN".equalsIgnoreCase(m.funcao)) {
                souAdmin = true;
                break;
            }
        }

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, (int) (12 * d), pad, (int) (8 * d));

        // 1. Código de Convite + Botão Copiar
        LinearLayout linhaCodigo = new LinearLayout(requireContext());
        linhaCodigo.setOrientation(LinearLayout.HORIZONTAL);
        linhaCodigo.setGravity(Gravity.CENTER_VERTICAL);
        linhaCodigo.setPadding(0, 0, 0, (int) (12 * d));

        String codigoStr = circulo.getCodigoConvite() != null ? circulo.getCodigoConvite() : "---";
        TextView tvCodigo = new TextView(requireContext());
        tvCodigo.setText("Código: " + codigoStr);
        tvCodigo.setTextSize(15f);
        tvCodigo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton btnCopiar = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnCopiar.setText("Copiar");
        btnCopiar.setOnClickListener(v -> copiarCodigoParaAreaDeTransferencia(codigoStr));

        linhaCodigo.addView(tvCodigo);
        linhaCodigo.addView(btnCopiar);
        root.addView(linhaCodigo);

        // 2. Subtítulo
        TextView tvSubtitulo = new TextView(requireContext());
        tvSubtitulo.setText(souAdmin ? "Integrantes (você é Administrador):" : "Integrantes do círculo:");
        tvSubtitulo.setTextSize(13f);
        tvSubtitulo.setPadding(0, (int) (4 * d), 0, (int) (8 * d));
        root.addView(tvSubtitulo);

        final androidx.appcompat.app.AlertDialog[] dialogRef = new androidx.appcompat.app.AlertDialog[1];

        for (Membro membro : circulo.membros) {
            LinearLayout linhaMembro = new LinearLayout(requireContext());
            linhaMembro.setOrientation(LinearLayout.HORIZONTAL);
            linhaMembro.setGravity(Gravity.CENTER_VERTICAL);
            linhaMembro.setPadding(0, (int) (6 * d), 0, (int) (6 * d));

            TextView tvInfo = new TextView(requireContext());
            String papel = "ADMIN".equalsIgnoreCase(membro.funcao) ? " (Admin)" : "";
            String eu = usuarioIdLogado.equals(membro.idUsuario) ? " • Você" : "";
            tvInfo.setText(membro.nome + papel + eu + "\n" + membro.status);
            tvInfo.setTextSize(13f);
            tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            linhaMembro.addView(tvInfo);

            // Botão para marcar qualquer integrante como Contato de Emergência
            if (!usuarioIdLogado.equals(membro.idUsuario)) {
                MaterialButton btnEmergencia = new MaterialButton(requireContext(), null, android.R.attr.borderlessButtonStyle);
                btnEmergencia.setText("+ SOS");
                btnEmergencia.setTextColor(Color.parseColor("#6C5CE7"));
                btnEmergencia.setOnClickListener(v -> {
                    ApiClient.getApiService()
                            .marcarMembroComoContatoEmergencia(usuarioIdLogado, membro.idUsuario)
                            .enqueue(new Callback<com.equipe1.aurora.domain.model.Contato>() {
                                @Override
                                public void onResponse(Call<com.equipe1.aurora.domain.model.Contato> call, Response<com.equipe1.aurora.domain.model.Contato> response) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(getContext(), membro.nome + " marcado como Contato de Emergência!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(getContext(), "Não foi possível marcar (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onFailure(Call<com.equipe1.aurora.domain.model.Contato> call, Throwable t) {
                                    if (isAdded() && getContext() != null) {
                                        Toast.makeText(getContext(), "Erro de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                });
                linhaMembro.addView(btnEmergencia);
            }

            // Botão Excluir visível apenas para o ADMIN
            if (souAdmin && !usuarioIdLogado.equals(membro.idUsuario) && circulo.getIdCirculo() != null) {
                MaterialButton btnExcluir = new MaterialButton(requireContext(), null, android.R.attr.borderlessButtonStyle);
                btnExcluir.setText("Excluir");
                btnExcluir.setTextColor(Color.parseColor("#D32F2F"));
                btnExcluir.setOnClickListener(v -> {
                    new MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Remover integrante")
                            .setMessage("Deseja remover " + membro.nome + " do círculo " + circulo.getNome() + "?")
                            .setPositiveButton("Remover", (dConfirm, w) -> {
                                ApiClient.getApiService()
                                        .removerMembroCirculo(circulo.getIdCirculo(), membro.idUsuario, usuarioIdLogado)
                                        .enqueue(new Callback<Void>() {
                                            @Override
                                            public void onResponse(Call<Void> call, Response<Void> response) {
                                                if (!isAdded() || getContext() == null) return;
                                                if (response.isSuccessful()) {
                                                    Toast.makeText(getContext(), membro.nome + " removido.", Toast.LENGTH_SHORT).show();
                                                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                                                    viewModel.carregarCirculosEMembros(usuarioIdLogado);
                                                } else {
                                                    Toast.makeText(getContext(), "Erro ao remover (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                                                }
                                            }

                                            @Override
                                            public void onFailure(Call<Void> call, Throwable t) {
                                                if (isAdded() && getContext() != null) {
                                                    Toast.makeText(getContext(), "Erro de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                                }
                                            }
                                        });
                            })
                            .setNegativeButton("Cancelar", null)
                            .show();
                });
                linhaMembro.addView(btnExcluir);
            }

            root.addView(linhaMembro);
        }

        dialogRef[0] = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Gerenciar: " + circulo.getNome())
                .setView(root)
                .setNeutralButton("Sair do Círculo", (dSair, wSair) -> confirmarSaidaDoCirculo(circulo))
                .setPositiveButton("Fechar", null)
                .show();
    }

    private void confirmarSaidaDoCirculo(Circulo circulo) {
        if (circulo.getIdCirculo() == null) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sair do Círculo")
                .setMessage("Tem certeza que deseja sair do círculo \"" + circulo.getNome() + "\"?")
                .setPositiveButton("Sair", (d, w) -> {
                    ApiClient.getApiService()
                            .sairDoCirculo(circulo.getIdCirculo(), usuarioIdLogado)
                            .enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(Call<Void> call, Response<Void> response) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(getContext(), "Você saiu do círculo " + circulo.getNome(), Toast.LENGTH_SHORT).show();
                                        circuloSelecionadoAtual = null;
                                        viewModel.carregarCirculosEMembros(usuarioIdLogado);
                                    } else {
                                        Toast.makeText(getContext(), "Não foi possível sair (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onFailure(Call<Void> call, Throwable t) {
                                    if (isAdded() && getContext() != null) {
                                        Toast.makeText(getContext(), "Erro de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirDialogCriarCirculo() {
        final EditText inputNome = new EditText(requireContext());
        inputNome.setHint("Ex: Família Silva, Casa...");

        LinearLayout container = new LinearLayout(requireContext());
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(inputNome);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Criar Novo Círculo")
                .setView(container)
                .setPositiveButton("Criar", (d, w) -> {
                    String nome = inputNome.getText().toString().trim();
                    if (nome.isEmpty()) {
                        Toast.makeText(getContext(), "Informe um nome para o círculo.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ApiClient.getApiService().criarCirculo(usuarioIdLogado, nome).enqueue(new Callback<Circulo>() {
                        @Override
                        public void onResponse(Call<Circulo> call, Response<Circulo> response) {
                            if (!isAdded() || getContext() == null) return;
                            if (response.isSuccessful() && response.body() != null) {
                                String codigo = response.body().getCodigoConvite();
                                new MaterialAlertDialogBuilder(requireContext())
                                        .setTitle("Círculo criado!")
                                        .setMessage("Compartilhe este código para convidar familiares:\n\n" + codigo)
                                        .setNeutralButton("Copiar Código", (d2, w2) -> copiarCodigoParaAreaDeTransferencia(codigo))
                                        .setPositiveButton("OK", null)
                                        .show();
                                viewModel.carregarCirculosEMembros(usuarioIdLogado);
                            } else {
                                Toast.makeText(getContext(), "Erro ao criar círculo (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Circulo> call, Throwable t) {
                            if (isAdded() && getContext() != null) {
                                Toast.makeText(getContext(), "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void abrirDialogEntrarCirculo() {
        final EditText inputCodigo = new EditText(requireContext());
        inputCodigo.setHint("Código de 6 caracteres (ex: A1B2C3)");

        LinearLayout container = new LinearLayout(requireContext());
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(inputCodigo);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Entrar em um Círculo")
                .setView(container)
                .setPositiveButton("Entrar", (d, w) -> {
                    String codigo = inputCodigo.getText().toString().trim().toUpperCase();
                    if (codigo.isEmpty()) {
                        Toast.makeText(getContext(), "Digite o código do círculo.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ApiClient.getApiService().entrarNoCirculo(usuarioIdLogado, codigo).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(Call<Void> call, Response<Void> response) {
                            if (!isAdded() || getContext() == null) return;
                            if (response.isSuccessful()) {
                                Toast.makeText(getContext(), "Você entrou no círculo!", Toast.LENGTH_SHORT).show();
                                viewModel.carregarCirculosEMembros(usuarioIdLogado);
                            } else {
                                Toast.makeText(getContext(), "Código inválido ou não encontrado.", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Void> call, Throwable t) {
                            if (isAdded() && getContext() != null) {
                                Toast.makeText(getContext(), "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void selecionarCirculo(Circulo c) {
        this.circuloSelecionadoAtual = c;
        adaptadorMembros.submit(c.membros);
        vinculacaoLayout.tvCirculoVazio.setVisibility(c.membros.isEmpty() ? View.VISIBLE : View.GONE);

        for (Marker m : marcadoresMembros) mapa.getOverlays().remove(m);
        marcadoresMembros.clear();

        int corBordaMembro = Color.parseColor("#00B894"); // Verde-água para diferenciar os familiares no mapa

        for (Membro mb : c.membros) {
            if (mb.lat == 0.0 && mb.lon == 0.0) continue;
            if (usuarioIdLogado != -1L && usuarioIdLogado.equals(mb.idUsuario)) continue;

            Marker m = new Marker(mapa);
            m.setPosition(new GeoPoint(mb.lat, mb.lon));
            m.setTitle(mb.nome);
            m.setSubDescription(mb.status);

            // Desenha o pino circular com a foto de perfil do membro (ou iniciais se não tiver foto)
            AvatarMapaHelper.aplicarAvatarNoMarcador(
                    requireContext(),
                    mapa,
                    m,
                    mb.nome,
                    mb.fotoUrl,
                    corBordaMembro
            );

            marcadoresMembros.add(m);
            mapa.getOverlays().add(m);
        }
        mapa.invalidate();
    }

    // =========================================================================
    // 8. CONFIGURAÇÕES DE ACESSIBILIDADE
    // =========================================================================

    private void configurarAcessibilidade() {
        ViewCompat.addAccessibilityAction(mapa, "Selecionar o ponto no centro do mapa", (v, args) -> {
            IGeoPoint centro = mapa.getMapCenter();
            selecionarLocal(new GeoPoint(centro.getLatitude(), centro.getLongitude()));
            return true;
        });
    }

    private void atualizarDescricaoAcessivel() {
        if (vinculacaoLayout == null || marcadorDestinoSelecionado == null) return;
        GeoPoint p = marcadorDestinoSelecionado.getPosition();
        String desc = vinculacaoLayout.tvNomeDoLocal.getText() + ". "
                + vinculacaoLayout.tvLocalizacaoEstado.getText() + ". "
                + vinculacaoLayout.tvDistanciaTempo.getText().toString().replace("(", ", ").replace(")", "") + ". "
                + String.format(new Locale("pt", "BR"), "Latitude %.6f, longitude %.6f", p.getLatitude(), p.getLongitude());
        vinculacaoLayout.blocoInfoLocal.setContentDescription(desc);
    }

    // =========================================================================
    // 9. SERVIÇOS DE LOCALIZAÇÃO E GPS DO DISPOSITIVO
    // =========================================================================

    private void checarPermissoesELocalizar() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            ativarLocalizacaoUsuario();
        } else {
            lancadorDePermissaoLocalizacao.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void ativarLocalizacaoUsuario() {
        if (getContext() == null || mapa == null) return;

        GpsMyLocationProvider provedorGps = new GpsMyLocationProvider(requireContext());
        provedorGps.setLocationUpdateMinTime(5000L); // Solicita leitura de GPS a cada 5 segundos

        marcadorMinhaLocalizacao = new MyLocationNewOverlay(provedorGps, mapa) {
            @Override
            public void onLocationChanged(android.location.Location novaLocalizacao, org.osmdroid.views.overlay.mylocation.IMyLocationProvider fonte) {
                super.onLocationChanged(novaLocalizacao, fonte);

                // Envia a posição GPS atual ao Spring Boot a cada 5 segundos
                if (novaLocalizacao != null && usuarioIdLogado != -1L) {
                    long agora = System.currentTimeMillis();
                    if ((agora - ultimoEnvioGpsMs) >= 5000L) {
                        ultimoEnvioGpsMs = agora;
                        viewModel.enviarPosicaoAtual(
                                usuarioIdLogado,
                                novaLocalizacao.getLatitude(),
                                novaLocalizacao.getLongitude(),
                                false
                        );
                    }
                }

                // 2. Atualiza a navegação em tempo real se houver destino selecionado
                if (novaLocalizacao != null && estaNavegandoAtivamente && marcadorDestinoSelecionado != null) {
                    GeoPoint coordenadaAtual = new GeoPoint(novaLocalizacao.getLatitude(), novaLocalizacao.getLongitude());
                    GeoPoint coordenadaDestino = marcadorDestinoSelecionado.getPosition();

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (vinculacaoLayout == null || marcadorDestinoSelecionado == null) return;
                            mapa.getController().animateTo(coordenadaAtual);
                            atualizarInformacoesDeTrajetoEmTempoReal(coordenadaAtual, coordenadaDestino);
                        });
                    }
                }
            }
        };

        // Substitui o bonequinho padrão do OSMdroid pela foto de perfil do usuário logado
        AvatarMapaHelper.aplicarAvatarNoUsuarioAtual(
                requireContext(),
                mapa,
                marcadorMinhaLocalizacao,
                usuarioNomeLogado,
                usuarioFotoUrlLogado
        );

        marcadorMinhaLocalizacao.enableMyLocation();
        marcadorMinhaLocalizacao.enableFollowLocation();

        marcadorMinhaLocalizacao.runOnFirstFix(() -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (mapa == null) return;
                    GeoPoint posicaoCapturada = marcadorMinhaLocalizacao.getMyLocation();
                    if (posicaoCapturada != null) {
                        if (usuarioIdLogado != -1L) {
                            ultimoEnvioGpsMs = System.currentTimeMillis();
                            viewModel.enviarPosicaoAtual(
                                    usuarioIdLogado,
                                    posicaoCapturada.getLatitude(),
                                    posicaoCapturada.getLongitude(),
                                    false
                            );
                        }
                        if ((getArguments() == null || !getArguments().containsKey("search_query"))
                                && viewModel.getPontoEsp32().getValue() == null) {
                            mapa.getController().animateTo(posicaoCapturada);
                        }
                    }
                });
            }
        });

        mapa.getOverlays().add(marcadorMinhaLocalizacao);
        mapa.invalidate();
    }

    private void centralizarNaLocalizacaoAtual() {
        if (marcadorMinhaLocalizacao != null && marcadorMinhaLocalizacao.getMyLocation() != null) {
            GeoPoint posicaoUsuario = marcadorMinhaLocalizacao.getMyLocation();
            mapa.getController().animateTo(posicaoUsuario);
            marcadorMinhaLocalizacao.enableFollowLocation();
            voltarParaCirculos();
        } else {
            Toast.makeText(getContext(), "Buscando sinal de GPS...", Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // 10. PESQUISA DE ENDEREÇOS E GEOCODIFICAÇÃO
    // =========================================================================

    private void buscarLocalizacaoPeloTexto(String textoPesquisado) {
        if (textoPesquisado.isEmpty()) return;

        final Context ctx = requireContext();
        executor.execute(() -> {
            Geocoder conversorTextoParaMapa = new Geocoder(ctx, Locale.getDefault());
            try {
                List<Address> enderecosEncontrados = conversorTextoParaMapa.getFromLocationName(textoPesquisado, 1);

                handlerPrincipal.post(() -> {
                    if (!isAdded() || vinculacaoLayout == null) return;

                    if (enderecosEncontrados != null && !enderecosEncontrados.isEmpty()) {
                        Address melhorEndereco = enderecosEncontrados.get(0);
                        GeoPoint coordenada = new GeoPoint(melhorEndereco.getLatitude(), melhorEndereco.getLongitude());

                        if (marcadorMinhaLocalizacao != null) {
                            marcadorMinhaLocalizacao.disableFollowLocation();
                        }

                        adicionarOuMoverMarcadorDeDestino(coordenada);
                        mostrarModoLocal();
                        idRequisicaoEndereco++;
                        aplicarEnderecoNaTela(extrairEndereco(melhorEndereco), coordenada);

                        executarCalculoDeRota();
                        comportamentoPainelInferior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                    } else {
                        Toast.makeText(getContext(), "Local não encontrado", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (IOException e) {
                handlerPrincipal.post(() ->
                        Toast.makeText(getContext(), "Erro ao buscar local", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void processarBuscaRecebida() {
        if (getArguments() != null && getArguments().containsKey("search_query")) {
            String textoRecebido = getArguments().getString("search_query");
            if (textoRecebido != null && !textoRecebido.isEmpty()) {
                vinculacaoLayout.etPesquisa.setText(textoRecebido);
                buscarLocalizacaoPeloTexto(textoRecebido);
            }
        }
    }

    // =========================================================================
    // 11. CÁLCULO E DESENHO DE ROTAS (API OSRM)
    // =========================================================================

    private void executarCalculoDeRota() {
        if (marcadorDestinoSelecionado == null) {
            Toast.makeText(getContext(), "Selecione um ponto no mapa primeiro.", Toast.LENGTH_SHORT).show();
            return;
        }

        GeoPoint coordenadaDestino = marcadorDestinoSelecionado.getPosition();
        GeoPoint coordenadaOrigem = (marcadorMinhaLocalizacao != null) ? marcadorMinhaLocalizacao.getMyLocation() : null;

        if (coordenadaOrigem == null) {
            vinculacaoLayout.tvDistanciaTempo.setText("Aguardando sinal do GPS...");
            Toast.makeText(getContext(), "Aguardando sinal do GPS...", Toast.LENGTH_SHORT).show();
            return;
        }

        vinculacaoLayout.tvDistanciaTempo.setText("Calculando rota...");
        baixarETracarRotaInternet(coordenadaOrigem, coordenadaDestino);
    }

    private void baixarETracarRotaInternet(GeoPoint origem, GeoPoint destino) {
        executor.execute(() -> {
            final List<JSONObject> rotasRecebidas = new ArrayList<>();

            try {
                String enderecoRequisicao = String.format(Locale.US,
                        "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&alternatives=true&steps=true",
                        origem.getLongitude(), origem.getLatitude(),
                        destino.getLongitude(), destino.getLatitude());

                URL linkUrl = new URL(enderecoRequisicao);
                HttpURLConnection conexao = (HttpURLConnection) linkUrl.openConnection();
                conexao.setRequestMethod("GET");
                conexao.setRequestProperty("User-Agent", Configuration.getInstance().getUserAgentValue());
                conexao.setConnectTimeout(8000);

                if (conexao.getResponseCode() == 200) {
                    BufferedReader leitorTextos = new BufferedReader(new InputStreamReader(conexao.getInputStream()));
                    StringBuilder respostaServidor = new StringBuilder();
                    String linhaTexto;
                    while ((linhaTexto = leitorTextos.readLine()) != null) {
                        respostaServidor.append(linhaTexto);
                    }
                    leitorTextos.close();

                    JSONObject objetoJsonCompleto = new JSONObject(respostaServidor.toString());
                    JSONArray conjuntoRotas = objetoJsonCompleto.getJSONArray("routes");
                    for (int i = 0; i < conjuntoRotas.length(); i++) {
                        rotasRecebidas.add(conjuntoRotas.getJSONObject(i));
                    }
                }
            } catch (Exception e) {
                Log.e("MAPA_ERRO", "Erro no cálculo da rota", e);
            }

            handlerPrincipal.post(() -> {
                if (!isAdded() || vinculacaoLayout == null) return;

                listaDadosRotasJson.clear();
                listaDadosRotasJson.addAll(rotasRecebidas);

                if (!listaDadosRotasJson.isEmpty()) {
                    desenharRotasRecebidasNoMapa(0);
                    estaNavegandoAtivamente = true;
                    viewModel.setEstaNavegando(true);

                    if (marcadorMinhaLocalizacao != null) {
                        marcadorMinhaLocalizacao.enableFollowLocation();
                    }
                } else {
                    vinculacaoLayout.tvDistanciaTempo.setText("Rota indisponível");
                    Toast.makeText(getContext(), "Não foi possível encontrar rotas.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void limparLinhasDesenhadasNoMapa() {
        for (Polyline linha : linhasDesenhadasDaRota) {
            mapa.getOverlays().remove(linha);
        }
        linhasDesenhadasDaRota.clear();
        mapa.invalidate();
    }

    private void desenharRotasRecebidasNoMapa(int indiceRotaSelecionada) {
        limparLinhasDesenhadasNoMapa();

        for (int i = 0; i < listaDadosRotasJson.size(); i++) {
            try {
                JSONObject informacaoRota = listaDadosRotasJson.get(i);
                JSONArray coordenadasRota = informacaoRota.getJSONObject("geometry").getJSONArray("coordinates");

                List<GeoPoint> pontosDaLinha = new ArrayList<>();
                for (int j = 0; j < coordenadasRota.length(); j++) {
                    JSONArray parDePontos = coordenadasRota.getJSONArray(j);
                    pontosDaLinha.add(new GeoPoint(parDePontos.getDouble(1), parDePontos.getDouble(0)));
                }

                Polyline linhaColorida = new Polyline(mapa);
                linhaColorida.setPoints(pontosDaLinha);

                final int indiceDestaRota = i;
                boolean ehARotaPrincipal = (i == indiceRotaSelecionada);

                if (ehARotaPrincipal) {
                    linhaColorida.getOutlinePaint().setColor(Color.parseColor("#6C5CE7"));
                    linhaColorida.getOutlinePaint().setStrokeWidth(16f);

                    double distanciaEmMetros = informacaoRota.getDouble("distance");
                    double duracaoEmSegundos = informacaoRota.getDouble("duration");

                    vinculacaoLayout.tvDistanciaTempo.setText(formatarTextoTempoEDistancia(duracaoEmSegundos, distanciaEmMetros));
                    atualizarDescricaoAcessivel();

                    escreverPassosDaNavegacaoNaTela(informacaoRota);
                } else {
                    linhaColorida.getOutlinePaint().setColor(Color.parseColor("#64748B"));
                    linhaColorida.getOutlinePaint().setStrokeWidth(10f);
                }

                linhaColorida.setOnClickListener((linhaTrocada, vistaDoMapa, eventoPosicao) -> {
                    desenharRotasRecebidasNoMapa(indiceDestaRota);
                    Toast.makeText(getContext(), "Rota " + (indiceDestaRota + 1) + " selecionada", Toast.LENGTH_SHORT).show();
                    return true;
                });

                linhasDesenhadasDaRota.add(linhaColorida);
                mapa.getOverlays().add(linhaColorida);

            } catch (Exception e) {
                Log.e("MAPA_ERRO", "Erro ao desenhar rota", e);
            }
        }
        mapa.invalidate();
    }

    private void atualizarInformacoesDeTrajetoEmTempoReal(GeoPoint coordenadaAtual, GeoPoint coordenadaDestino) {
        double distanciaQueFalta = coordenadaAtual.distanceToAsDouble(coordenadaDestino);
        double tempoEstimadoRestante = distanciaQueFalta / 8.3;

        vinculacaoLayout.tvDistanciaTempo.setText(formatarTextoTempoEDistancia(tempoEstimadoRestante, distanciaQueFalta));

        if (distanciaQueFalta < 15.0) {
            estaNavegandoAtivamente = false;
            viewModel.setEstaNavegando(false);
            vinculacaoLayout.tvDistanciaTempo.setText("Você chegou ao seu destino!");
            Toast.makeText(getContext(), "Você chegou ao seu destino!", Toast.LENGTH_LONG).show();
        }
        atualizarDescricaoAcessivel();
    }

    // =========================================================================
    // 12. RENDERIZAÇÃO DAS CAMADAS DE RISCO, BAIRROS E CRIMES
    // =========================================================================

    private void limparCamadasDeRiscoDoMapa() {
        for (Overlay overlay : camadasRiscosList) {
            mapa.getOverlays().remove(overlay);
        }
        camadasRiscosList.clear();
        mapa.invalidate();
    }

    private void desenharAreasDeRisco(List<AreaRisco> listaRiscos) {
        if (listaRiscos == null || !Boolean.TRUE.equals(viewModel.getExibirAreasRisco().getValue())) return;

        for (AreaRisco risco : listaRiscos) {
            try {
                if (risco.getLatitude() == 0.0 || risco.getLongitude() == 0.0) continue;

                GeoPoint ponto = new GeoPoint(risco.getLatitude(), risco.getLongitude());

                Marker marker = new Marker(mapa);
                marker.setPosition(ponto);
                marker.setTitle(risco.getNomeArea() + (risco.getTipoCrime() != null ? " (" + risco.getTipoCrime() + ")" : ""));
                marker.setSnippet(risco.getDescricaoArea());
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                configurarIconePorCrime(marker, risco.getTipoCrime());

                mapa.getOverlays().add(marker);
                camadasRiscosList.add(marker);

                Polygon circle = new Polygon(mapa);
                double raio = risco.getRaioMetros() > 0 ? risco.getRaioMetros() : 100.0;
                circle.setPoints(Polygon.pointsAsCircle(ponto, raio));

                String nivel = risco.getNivelRisco() != null ? risco.getNivelRisco().toUpperCase() : "MEDIO";
                if (nivel.contains("ALTO") || nivel.contains("CRITICO")) {
                    circle.setFillColor(Color.argb(70, 255, 0, 0));
                    circle.setStrokeColor(Color.RED);
                } else {
                    circle.setFillColor(Color.argb(70, 255, 235, 59));
                    circle.setStrokeColor(Color.parseColor("#FBC02D"));
                }
                circle.setStrokeWidth(2f);

                mapa.getOverlays().add(circle);
                camadasRiscosList.add(circle);

            } catch (Exception e) {
                Log.e("MAPA_ERRO", "Erro ao desenhar área de risco", e);
            }
        }
        mapa.invalidate();
    }

    private List<GeoPoint> converterStringParaGeoPoints(String coordsStr) {
        List<GeoPoint> pontos = new ArrayList<>();
        if (coordsStr == null || coordsStr.trim().isEmpty()) {
            return pontos;
        }

        String[] vertices = coordsStr.split(";");
        for (String vertice : vertices) {
            String[] latLon = vertice.split(",");
            if (latLon.length == 2) {
                try {
                    double lat = Double.parseDouble(latLon[0].trim());
                    double lon = Double.parseDouble(latLon[1].trim());
                    pontos.add(new GeoPoint(lat, lon));
                } catch (NumberFormatException ignored) {}
            }
        }
        return pontos;
    }

    private void desenharPoligonosBairros(List<BairroPoligono> listaBairros) {
        if (listaBairros == null || !Boolean.TRUE.equals(viewModel.getExibirAreasRisco().getValue())) return;

        for (BairroPoligono bairro : listaBairros) {
            List<GeoPoint> pontosGeo = converterStringParaGeoPoints(bairro.getCoordenadasVertices());
            if (pontosGeo == null || pontosGeo.isEmpty()) continue;

            Polygon poligono = new Polygon(mapa);
            poligono.setPoints(pontosGeo);
            poligono.setTitle("Bairro: " + bairro.getNomeBairro() + " (Risco: " + bairro.getNivelRisco() + ")");

            String nivelRisco = bairro.getNivelRisco() != null ? bairro.getNivelRisco().toUpperCase() : "MEDIO";
            switch (nivelRisco) {
                case "ALTO":
                    poligono.setFillColor(Color.parseColor("#4DFF0000"));
                    poligono.setStrokeColor(Color.parseColor("#FF0000"));
                    break;
                case "MEDIO":
                    poligono.setFillColor(Color.parseColor("#4DFFFF00"));
                    poligono.setStrokeColor(Color.parseColor("#D4AC0D"));
                    break;
                default:
                    poligono.setFillColor(Color.parseColor("#4D00FF00"));
                    poligono.setStrokeColor(Color.parseColor("#00FF00"));
                    break;
            }

            poligono.setStrokeWidth(3f);
            mapa.getOverlays().add(0, poligono);
            camadasRiscosList.add(poligono);
        }
        mapa.invalidate();
    }

    private void desenharOcorrenciasCrimes(List<OcorrenciaCrime> listaCrimes) {
        if (listaCrimes == null || !Boolean.TRUE.equals(viewModel.getExibirAreasRisco().getValue())) return;

        for (OcorrenciaCrime crime : listaCrimes) {
            GeoPoint ponto = new GeoPoint(crime.getLatitude(), crime.getLongitude());

            Marker marker = new Marker(mapa);
            marker.setPosition(ponto);
            marker.setTitle(crime.getTipoCrime());
            marker.setSnippet(crime.getDescricao());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            configurarIconePorCrime(marker, crime.getTipoCrime());

            mapa.getOverlays().add(marker);
            camadasRiscosList.add(marker);
        }
        mapa.invalidate();
    }

    private void configurarIconePorCrime(Marker marker, String tipoCrime) {
        if (tipoCrime == null || !isAdded() || getContext() == null) return;
        String tipo = tipoCrime.toLowerCase();

        if (tipo.contains("roubo") || tipo.contains("assalto")) {
            marker.setIcon(ContextCompat.getDrawable(requireContext(), android.R.drawable.ic_menu_myplaces));
        } else if (tipo.contains("furto")) {
            marker.setIcon(ContextCompat.getDrawable(requireContext(), android.R.drawable.ic_menu_info_details));
        } else {
            marker.setIcon(ContextCompat.getDrawable(requireContext(), android.R.drawable.ic_dialog_alert));
        }
    }

    // =========================================================================
    // 13. NAVEGAÇÃO PASSO A PASSO
    // =========================================================================

    private void escreverPassosDaNavegacaoNaTela(JSONObject jsonCompletoRota) {
        try {
            SpannableStringBuilder textoComOsPassos = new SpannableStringBuilder();
            JSONArray blocosDaRota = jsonCompletoRota.getJSONArray("legs");

            if (blocosDaRota.length() > 0) {
                JSONArray passos = blocosDaRota.getJSONObject(0).getJSONArray("steps");
                textoComOsPassos.append("🟢 Ponto de Partida\n\n");

                for (int i = 0; i < passos.length(); i++) {
                    JSONObject passo = passos.getJSONObject(i);
                    String nomeRua = passo.optString("name", "");
                    double metros = passo.optDouble("distance", 0);

                    JSONObject maneuver = passo.optJSONObject("maneuver");
                    String modifier = (maneuver != null) ? maneuver.optString("modifier", "") : "";
                    String type = (maneuver != null) ? maneuver.optString("type", "") : "";

                    String iconeManobra = obterIconeManobra(type, modifier);
                    String distStr = metros < 1000 ? String.format(Locale.getDefault(), "%.0f m", metros) : String.format(Locale.getDefault(), "%.1f km", metros / 1000.0);

                    textoComOsPassos.append(iconeManobra).append(" ");
                    if (!nomeRua.isEmpty()) {
                        textoComOsPassos.append("Siga por ").append(nomeRua);
                    } else {
                        textoComOsPassos.append("Continue no trajeto");
                    }
                    textoComOsPassos.append(" (").append(distStr).append(")\n\n");
                }
                textoComOsPassos.append("🔴 Chegada ao Destino");
                vinculacaoLayout.tvEtapasDetalhes.setText(textoComOsPassos);
            }
        } catch (Exception e) {
            Log.e("MAPA_ERRO", "Erro ao formatar etapas", e);
            vinculacaoLayout.tvEtapasDetalhes.setText("• Toque no botão de rota para ver as instruções detalhadas.");
        }
    }

    private String obterIconeManobra(String type, String modifier) {
        if (modifier.contains("right")) return "↗️ Virar à direita";
        if (modifier.contains("left")) return "↖️ Virar à esquerda";
        if (modifier.contains("slight right")) return "↗️ Mantenha-se à direita";
        if (modifier.contains("slight left")) return "↖️ Mantenha-se à esquerda";
        if (modifier.contains("sharp right")) return "↪ Curva acentuada à direita";
        if (modifier.contains("sharp left")) return "↩️ Curva acentuada à esquerda";
        if (modifier.contains("uturn")) return "🔄 Faça o retorno";
        return "⬆️ Siga em frente";
    }

    // =========================================================================
    // 14. MÉTODOS AUXILIARES DE GEOCODIFICAÇÃO E SUPORTE
    // =========================================================================

    private void adicionarOuMoverMarcadorDeDestino(GeoPoint coordenada) {
        if (marcadorDestinoSelecionado == null) {
            marcadorDestinoSelecionado = new Marker(mapa);
            marcadorDestinoSelecionado.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marcadorDestinoSelecionado.setInfoWindow(null);
            mapa.getOverlays().add(marcadorDestinoSelecionado);
        }
        marcadorDestinoSelecionado.setPosition(coordenada);
        mapa.getController().animateTo(coordenada);
        mapa.invalidate();
    }

    private void obterEnderecoGeocodificado(GeoPoint coordenada) {
        vinculacaoLayout.tvCoordenadas.setText(formatarCoordenadas(coordenada));
        vinculacaoLayout.tvNomeDoLocal.setText("Buscando endereço...");
        vinculacaoLayout.tvLocalizacaoEstado.setText("");
        atualizarDescricaoAcessivel();

        final long id = ++idRequisicaoEndereco;
        final Context ctx = requireContext();

        executor.execute(() -> {
            String[] endereco = {"Local selecionado", "Endereço indisponível"};
            try {
                Geocoder descodificador = new Geocoder(ctx, new Locale("pt", "BR"));
                List<Address> locais = descodificador.getFromLocation(coordenada.getLatitude(), coordenada.getLongitude(), 1);
                if (locais != null && !locais.isEmpty()) {
                    endereco = extrairEndereco(locais.get(0));
                }
            } catch (IOException ignorado) {
                endereco = new String[]{"Local selecionado", "Sem conexão para buscar o endereço"};
            }

            final String[] resultado = endereco;
            handlerPrincipal.post(() -> {
                if (!isAdded() || vinculacaoLayout == null || id != idRequisicaoEndereco) return;
                aplicarEnderecoNaTela(resultado, coordenada);
            });
        });
    }

    private void aplicarEnderecoNaTela(String[] endereco, GeoPoint coordenada) {
        vinculacaoLayout.tvNomeDoLocal.setText(endereco[0]);
        vinculacaoLayout.tvLocalizacaoEstado.setText(endereco[1]);
        vinculacaoLayout.tvCoordenadas.setText(formatarCoordenadas(coordenada));
        atualizarDescricaoAcessivel();
    }

    private String[] extrairEndereco(Address a) {
        String rua = a.getThoroughfare();
        if (rua != null) {
            if (a.getSubThoroughfare() != null) rua += ", " + a.getSubThoroughfare();
        } else {
            rua = a.getFeatureName() != null ? a.getFeatureName() : "Local sem nome";
        }

        StringBuilder sb = new StringBuilder();
        if (a.getSubLocality() != null) sb.append(a.getSubLocality()).append(", ");
        if (a.getLocality() != null) sb.append(a.getLocality());
        String uf = ufDe(a.getAdminArea());
        if (!uf.isEmpty()) sb.append(" - ").append(uf);

        return new String[]{rua, sb.length() > 0 ? sb.toString() : "Localização aproximada"};
    }

    private static final String[][] UFS = {
            {"Acre","AC"},{"Alagoas","AL"},{"Amapá","AP"},{"Amazonas","AM"},{"Bahia","BA"},{"Ceará","CE"},
            {"Distrito Federal","DF"},{"Espírito Santo","ES"},{"Goiás","GO"},{"Maranhão","MA"},
            {"Mato Grosso","MT"},{"Mato Grosso do Sul","MS"},{"Minas Gerais","MG"},{"Pará","PA"},
            {"Paraíba","PB"},{"Paraná","PR"},{"Pernambuco","PE"},{"Piauí","PI"},{"Rio de Janeiro","RJ"},
            {"Rio Grande do Norte","RN"},{"Rio Grande do Sul","RS"},{"Rondônia","RO"},{"Roraima","RR"},
            {"Santa Catarina","SC"},{"São Paulo","SP"},{"Sergipe","SE"},{"Tocantins","TO"}};

    private static String ufDe(String estado) {
        if (estado == null) return "";
        if (estado.length() == 2) return estado.toUpperCase();
        for (String[] par : UFS) if (par[0].equalsIgnoreCase(estado)) return par[1];
        return estado;
    }

    private String formatarCoordenadas(GeoPoint p) {
        return String.format(Locale.US, "Lat: %.7f | Lon: %.7f", p.getLatitude(), p.getLongitude());
    }

    private String formatarTextoTempoEDistancia(double segundos, double metros) {
        int minutos = (int) Math.ceil(segundos / 60.0);
        String textoTempo = minutos < 60 ? minutos + " min" : (minutos / 60) + " h " + (minutos % 60) + " min";
        String textoDistancia = metros < 1000 ? String.format(Locale.getDefault(), "%.0f m", metros) : String.format(Locale.getDefault(), "%.1f km", metros / 1000.0);
        return textoTempo + " (" + textoDistancia + ")";
    }
}