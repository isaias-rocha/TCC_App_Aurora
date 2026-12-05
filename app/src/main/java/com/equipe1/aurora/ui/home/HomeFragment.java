package com.equipe1.aurora.ui.home;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.preference.PreferenceManager;

import com.bumptech.glide.Glide;
import com.equipe1.aurora.R;
import com.equipe1.aurora.databinding.FragmentHomeBinding;
import com.equipe1.aurora.domain.model.Circulo;
import com.equipe1.aurora.domain.model.Contato;
import com.equipe1.aurora.domain.model.Membro;
import com.equipe1.aurora.domain.model.MembroMapaDTO;
import com.equipe1.aurora.rede.api.ApiClient;
import com.equipe1.aurora.ui.auth.LoginActivity;
import com.equipe1.aurora.ui.perfil.InfoPessoaisActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;

public class HomeFragment extends Fragment {

    // Instâncias do ViewModel e ViewBinding
    private HomeViewModel viewModel;
    private FragmentHomeBinding binding;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuração de carregamento das preferências e User-Agent do mapa
        Context contexto = requireActivity().getApplicationContext();
        Configuration.getInstance().load(contexto, PreferenceManager.getDefaultSharedPreferences(contexto));
        Configuration.getInstance().setUserAgentValue(contexto.getPackageName());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflação do layout utilizando ViewBinding
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Inicialização do ViewModel da arquitetura MVVM
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // Chamada dos métodos de inicialização e tratamento da UI
        configurarMapaPreview();
        configurarOuvintes();
        configurarObservadores();
        configurarGestoVoltar();
    }

    // Configuração inicial da pré-visualização do mapa interativo
    private void configurarMapaPreview() {
        if (binding.mapaPreview == null) return;

        binding.mapaPreview.setTileSource(TileSourceFactory.MAPNIK);
        binding.mapaPreview.setMultiTouchControls(false);
        binding.mapaPreview.setClickable(false);
        binding.mapaPreview.setFocusable(false);

        IMapController controladorMapa = binding.mapaPreview.getController();
        controladorMapa.setZoom(15.0);
        GeoPoint pontoInicial = new GeoPoint(-23.5505, -46.6333);
        controladorMapa.setCenter(pontoInicial);
    }

    // Configuração de eventos de clique e ações do usuário
    private void configurarOuvintes() {

        // A. Clique no Cabeçalho de Perfil -> Redireciona para a tela oficial de Informações Pessoais
        binding.llHeaderProfile.setOnClickListener(v -> {
            anunciarTalkBack("Navegando para o perfil do usuário");
            try {
                startActivity(new Intent(requireContext(), InfoPessoaisActivity.class));
            } catch (Exception e) {
                Toast.makeText(getContext(), "Não foi possível abrir o perfil.", Toast.LENGTH_SHORT).show();
            }
        });

        // B. Clique na sobreposição do Mapa
        binding.viewMapaCliqueSobreposicao.setOnClickListener(v -> abrirTelaMapa());

        // C. Pesquisa de locais
        binding.etPesquisa.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {

                String textoBusca = binding.etPesquisa.getText().toString().trim();
                if (!textoBusca.isEmpty()) {
                    anunciarTalkBack("Pesquisando por " + textoBusca);
                    Bundle argumentos = new Bundle();
                    argumentos.putString("search_query", textoBusca);
                    try {
                        Navigation.findNavController(v).navigate(R.id.nav_mapa, argumentos);
                    } catch (Exception e) {
                        abrirTelaMapa();
                    }
                }
                return true;
            }
            return false;
        });

        // D. Botões do menu rápido
        binding.btnRotasSalvas.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo Mensagens e Contatos");
            startActivity(new Intent(requireContext(), com.equipe1.aurora.ui.mensagens.MensagensActivity.class));
        });

        binding.btnSecaoCirculos.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo Círculos de Segurança no Mapa");
            abrirTelaMapa();
        });

        binding.btnHistorico.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo Histórico de Alertas");
            startActivity(new Intent(requireContext(), com.equipe1.aurora.ui.historico.HistoricoActivity.class));
        });

        binding.btnSecaoDispositivo.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo Dispositivos");
            try {
                Navigation.findNavController(v).navigate(R.id.drawer_dispositivo);
            } catch (Exception e) {
                Toast.makeText(getContext(), "Dispositivos abertos", Toast.LENGTH_SHORT).show();
            }
        });

        // E. Gerenciamento e adição de Círculos
        binding.tvGerenciarCirculos.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo gerenciamento de círculos");
            Toast.makeText(getContext(), "Gerenciando círculos", Toast.LENGTH_SHORT).show();
        });

        binding.cardAddCirculo.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo tela para criar novo círculo");
            Toast.makeText(getContext(), "Criar novo círculo", Toast.LENGTH_SHORT).show();
        });

        // F. Ver contatos
        binding.tvVerTodos.setOnClickListener(v -> {
            anunciarTalkBack("Abrindo lista de mensagens e contatos");
            startActivity(new Intent(requireContext(), com.equipe1.aurora.ui.mensagens.MensagensActivity.class));
        });
    }

    // Observadores LiveData para atualização reativa
    private void configurarObservadores() {
        viewModel.getObterNomeUsuario().observe(getViewLifecycleOwner(), nome -> {
            if (nome != null) {
                binding.tvNomeUsuario.setText(nome);
                binding.llHeaderProfile.setContentDescription(
                        "Perfil do usuário. Olá, " + nome + ". Toque para abrir as configurações do seu perfil."
                );
            }
        });
    }

    // Interceptação do gesto / botão de voltar quando estiver na Home
    private void configurarGestoVoltar() {
        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        exibirDialogoConfirmacaoSair();
                    }
                }
        );
    }

    // Exibição da caixa de diálogo pedindo confirmação para encerrar a sessão/sair
    private void exibirDialogoConfirmacaoSair() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Encerrar Sessão")
                .setMessage("Deseja realmente sair da sua conta?")
                .setPositiveButton("Sair", (dialog, which) -> encerrarSessao())
                .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // Método responsável por deslogar o usuário e retornar à tela de Login
    private void encerrarSessao() {
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    // Utilitário de acessibilidade
    private void anunciarTalkBack(String mensagem) {
        if (getView() != null) {
            getView().announceForAccessibility(mensagem);
        }
    }

    // Navegação para a aba do mapa
    private void abrirTelaMapa() {
        anunciarTalkBack("Abrindo mapa interativo em tela cheia");
        BottomNavigationView navegacaoInferior = requireActivity().findViewById(R.id.bottom_navigation);
        if (navegacaoInferior != null) {
            navegacaoInferior.setSelectedItemId(R.id.nav_mapa);
        }
    }

    private void carregarPerfilNoCabecalho() {
        if (!isAdded() || binding == null) return;

        SharedPreferences prefs = requireActivity().getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        String nomeCompleto = prefs.getString("usuarioNome_logado", "Usuário");
        String fotoUrl = prefs.getString("usuarioFotoUrl_logado", "");

        // Exibe o primeiro nome (ou nome completo, se preferir)
        String primeiroNome = nomeCompleto.trim().split("\\s+")[0];
        binding.tvNomeUsuario.setText(primeiroNome);
        binding.llHeaderProfile.setContentDescription(
                "Perfil do usuário. Olá, " + nomeCompleto + ". Toque para abrir as configurações do seu perfil."
        );

        // Carrega a foto de perfil no ShapeableImageView (img_foto_perfil)
        if (fotoUrl != null && !fotoUrl.trim().isEmpty()) {
            binding.imgFotoPerfil.setPadding(0, 0, 0, 0); // Remove o padding do ícone padrão para a foto preencher o círculo
            Glide.with(this)
                    .load(fotoUrl)
                    .placeholder(R.drawable.ic_perfil2)
                    .error(R.drawable.ic_perfil2)
                    .circleCrop()
                    .into(binding.imgFotoPerfil);
        } else {
            int pad = Math.round(4 * getResources().getDisplayMetrics().density);
            binding.imgFotoPerfil.setPadding(pad, pad, pad, pad);
            binding.imgFotoPerfil.setImageResource(R.drawable.ic_perfil2);
        }
    }

    private void carregarCirculosDoUsuario() {
        if (!isAdded() || binding == null) return;

        SharedPreferences prefs = requireActivity().getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        Long usuarioId = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));

        if (usuarioId == -1L) {
            renderizarCirculosNaTela(gerarCirculosPadrao());
            return;
        }

        ApiClient.getApiService().listarMembrosCirculos(usuarioId).enqueue(new Callback<List<MembroMapaDTO>>() {
            @Override
            public void onResponse(Call<List<MembroMapaDTO>> call, Response<List<MembroMapaDTO>> response) {
                if (!isAdded() || binding == null) return;

                List<Circulo> circulos = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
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
                        circulo.membros.add(new Membro("Integrante", "Ativo", 100, 0.0, 0.0));
                    }
                    circulos.addAll(agrupado.values());
                }

                if (circulos.isEmpty()) {
                    circulos.addAll(gerarCirculosPadrao());
                }

                renderizarCirculosNaTela(circulos);
            }

            @Override
            public void onFailure(Call<List<MembroMapaDTO>> call, Throwable t) {
                if (isAdded() && binding != null) {
                    renderizarCirculosNaTela(gerarCirculosPadrao());
                }
            }
        });
    }

    private List<Circulo> gerarCirculosPadrao() {
        List<Circulo> lista = new ArrayList<>();
        List<Membro> m1 = new ArrayList<>();
        m1.add(new Membro("Matheus", "Ativo", 100, 0.0, 0.0));
        m1.add(new Membro("Luiz", "Ativo", 100, 0.0, 0.0));
        m1.add(new Membro("Ana", "Ativo", 100, 0.0, 0.0));
        lista.add(new Circulo(1L, "TRindade", "A1B2C3", m1));

        List<Membro> m2 = new ArrayList<>();
        m2.add(new Membro("Pai", "Ativo", 100, 0.0, 0.0));
        m2.add(new Membro("Mãe", "Ativo", 100, 0.0, 0.0));
        lista.add(new Circulo(2L, "Família", "X9Y8Z7", m2));
        return lista;
    }

    private void renderizarCirculosNaTela(List<Circulo> circulos) {
        if (!isAdded() || binding == null) return;

        binding.containerCirculos.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int widthPx = Math.round(130 * density);
        int heightPx = Math.round(85 * density);
        int marginPx = Math.round(12 * density);

        int colorPrimary = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorPrimaryFixed, Color.parseColor("#6C5CE7"));
        int colorSurface = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorSurface, Color.BLACK);
        int colorOnSurface = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurface, Color.WHITE);
        int colorOnSurfaceVariant = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);

        for (Circulo c : circulos) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(widthPx, heightPx);
            lp.setMarginEnd(marginPx);
            card.setLayoutParams(lp);
            card.setRadius(12 * density);
            card.setCardElevation(0);
            card.setStrokeWidth(Math.round(1.5f * density));
            card.setStrokeColor(colorPrimary);
            card.setCardBackgroundColor(colorSurface);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout layoutInterno = new LinearLayout(requireContext());
            layoutInterno.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            layoutInterno.setOrientation(LinearLayout.VERTICAL);
            layoutInterno.setGravity(Gravity.CENTER);
            int p = Math.round(8 * density);
            layoutInterno.setPadding(p, p, p, p);

            ImageView icone = new ImageView(requireContext());
            icone.setLayoutParams(new LinearLayout.LayoutParams(Math.round(24 * density), Math.round(24 * density)));
            icone.setImageResource(R.drawable.ic_circulo);
            icone.setColorFilter(colorPrimary);
            layoutInterno.addView(icone);

            TextView tvTitulo = new TextView(requireContext());
            tvTitulo.setText(c.getNome());
            tvTitulo.setTextSize(12f);
            tvTitulo.setTypeface(null, Typeface.BOLD);
            tvTitulo.setTextColor(colorOnSurface);
            tvTitulo.setMaxLines(1);
            tvTitulo.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lpT = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpT.topMargin = Math.round(4 * density);
            tvTitulo.setLayoutParams(lpT);
            layoutInterno.addView(tvTitulo);

            TextView tvQtd = new TextView(requireContext());
            int qtd = c.membros != null ? c.membros.size() : 0;
            tvQtd.setText(qtd + (qtd == 1 ? " membro" : " membros"));
            tvQtd.setTextSize(10f);
            tvQtd.setTextColor(colorOnSurfaceVariant);
            layoutInterno.addView(tvQtd);

            card.addView(layoutInterno);
            card.setOnClickListener(v -> abrirTelaMapa());

            binding.containerCirculos.addView(card);
        }

        // Insere o card "+ Novo círculo" ao final dos círculos
        binding.containerCirculos.addView(binding.cardAddCirculo);
    }

    private void carregarContatosProximos() {
        if (!isAdded() || binding == null) return;

        SharedPreferences prefs = requireActivity().getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        Long usuarioId = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));

        if (usuarioId == -1L) {
            renderizarContatosNaTela(new ArrayList<>());
            return;
        }

        ApiClient.getApiService().listarContatos(usuarioId).enqueue(new Callback<List<Contato>>() {
            @Override
            public void onResponse(Call<List<Contato>> call, Response<List<Contato>> response) {
                if (!isAdded() || binding == null) return;

                List<Contato> contatos = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    contatos.addAll(response.body());
                }

                renderizarContatosNaTela(contatos);
            }

            @Override
            public void onFailure(Call<List<Contato>> call, Throwable t) {
                if (isAdded() && binding != null) {
                    renderizarContatosNaTela(new ArrayList<>());
                }
            }
        });
    }

    private List<Contato> gerarContatosPadrao() {
        List<Contato> lista = new ArrayList<>();
        Contato c1 = new Contato(1L, "Matheus Trindade", "(11) 98765-4321", true);
        c1.setUrlFoto("");
        c1.setParentesco("150 metros");

        Contato c2 = new Contato(2L, "Luiz Almeida", "(11) 91234-5678", false);
        c2.setUrlFoto("");
        c2.setParentesco("321 metros");

        Contato c3 = new Contato(3L, "Ana Silva", "(11) 99999-8888", true);
        c3.setUrlFoto("");
        c3.setParentesco("500 metros");

        lista.add(c1);
        lista.add(c2);
        lista.add(c3);
        return lista;
    }

    private void renderizarContatosNaTela(List<Contato> contatos) {
        if (!isAdded() || binding == null) return;

        binding.containerContatos.removeAllViews();

        float density = getResources().getDisplayMetrics().density;
        int imgSizePx = Math.round(60 * density);
        int marginEndPx = Math.round(24 * density);
        int colorPrimary = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorPrimaryFixed, Color.parseColor("#6C5CE7"));
        int colorOnSurface = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurface, Color.WHITE);
        int colorOnSurfaceVariant = MaterialColors.getColor(requireContext(), com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);

        for (Contato c : contatos) {
            LinearLayout containerItem = new LinearLayout(requireContext());
            LinearLayout.LayoutParams lpItem = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpItem.setMarginEnd(marginEndPx);
            containerItem.setLayoutParams(lpItem);
            containerItem.setOrientation(LinearLayout.VERTICAL);
            containerItem.setGravity(Gravity.CENTER);
            containerItem.setClickable(true);
            containerItem.setFocusable(true);

            com.google.android.material.imageview.ShapeableImageView imgFoto =
                    new com.google.android.material.imageview.ShapeableImageView(requireContext());
            imgFoto.setLayoutParams(new LinearLayout.LayoutParams(imgSizePx, imgSizePx));
            imgFoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imgFoto.setStrokeWidth(2 * density);
            imgFoto.setStrokeColor(ColorStateList.valueOf(c.isSos() ? Color.parseColor("#E53935") : colorPrimary));
            imgFoto.setShapeAppearanceModel(
                    imgFoto.getShapeAppearanceModel().toBuilder()
                            .setAllCornerSizes(imgSizePx / 2f)
                            .build()
            );

            if (c.getUrlFoto() != null && !c.getUrlFoto().trim().isEmpty()) {
                Glide.with(this)
                        .load(c.getUrlFoto())
                        .placeholder(R.drawable.ic_perfil2)
                        .error(R.drawable.ic_perfil2)
                        .circleCrop()
                        .into(imgFoto);
            } else {
                imgFoto.setImageResource(R.drawable.ic_perfil2);
            }
            containerItem.addView(imgFoto);

            TextView tvNome = new TextView(requireContext());
            tvNome.setText(c.getNome());
            tvNome.setTextSize(12f);
            tvNome.setTypeface(null, Typeface.BOLD);
            tvNome.setTextColor(colorOnSurface);
            tvNome.setMaxLines(1);
            tvNome.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lpN = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lpN.topMargin = Math.round(8 * density);
            tvNome.setLayoutParams(lpN);
            containerItem.addView(tvNome);

            TextView tvSub = new TextView(requireContext());
            String sub = (c.getParentesco() != null && !c.getParentesco().isEmpty())
                    ? c.getParentesco()
                    : (c.isSos() ? "🚨 SOS Ativo" : "Contato de Emergência");
            tvSub.setText(sub);
            tvSub.setTextSize(10f);
            tvSub.setTextColor(c.isSos() ? Color.parseColor("#E53935") : colorOnSurfaceVariant);
            containerItem.addView(tvSub);

            containerItem.setOnClickListener(v -> {
                startActivity(new Intent(requireContext(), com.equipe1.aurora.ui.mensagens.MensagensActivity.class));
            });

            binding.containerContatos.addView(containerItem);
        }
    }

    // Gerenciamento do ciclo de vida do componente MapView
    @Override
    public void onResume() {
        super.onResume();
        if (binding.mapaPreview != null) binding.mapaPreview.onResume();
        carregarPerfilNoCabecalho();
        carregarCirculosDoUsuario();
        carregarContatosProximos();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (binding.mapaPreview != null) binding.mapaPreview.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding.mapaPreview != null) {
            binding.mapaPreview.onDetach();
        }
        binding = null;
    }
}