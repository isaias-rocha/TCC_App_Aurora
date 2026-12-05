package com.equipe1.aurora.ui.mensagens;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.equipe1.aurora.databinding.ActivityMensagensBinding;
import com.equipe1.aurora.domain.model.Contato;
import com.equipe1.aurora.domain.model.SolicitacaoContatoDTO;
import com.equipe1.aurora.rede.api.ApiClient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MensagensActivity extends AppCompatActivity {

    private ActivityMensagensBinding binding;
    private ConversaAdapter adapter;
    private Long usuarioIdLogado = -1L;

    private final List<Contato> todosContatos = new ArrayList<>();
    private final Handler handlerAtualizacao = new Handler(Looper.getMainLooper());
    private final Set<Long> solicitacoesJaExibidas = new HashSet<>();
    private boolean dialogoSolicitacaoAberto = false;

    private final Runnable atualizadorRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isFinishing() && usuarioIdLogado != -1L) {
                carregarContatosDaApi();
                verificarSolicitacoesPendentes();
                handlerAtualizacao.postDelayed(this, 5000L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMensagensBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        SharedPreferences prefs = getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        usuarioIdLogado = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));

        configurarLista();
        configurarListeners();
    }

    private void configurarLista() {
        adapter = new ConversaAdapter(new ConversaAdapter.OnConversaListener() {
            @Override
            public void onCardClick(Contato contato) {
                Intent intent = new Intent(MensagensActivity.this, ChatActivity.class);
                Long idDestino = (contato.getUsuarioId() != null && contato.getUsuarioId() != 0L)
                        ? contato.getUsuarioId()
                        : (contato.getId() != null ? contato.getId() : -1L);
                intent.putExtra("CONTATO_ID", idDestino);
                intent.putExtra("CONTATO_NOME", contato.getNome());
                intent.putExtra("CONTATO_TELEFONE", contato.getTelefone());
                intent.putExtra("CONTATO_FOTO", contato.getUrlFoto());
                intent.putExtra("CONTATO_IS_SOS", contato.isSos());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(Contato contato) {
                if (contato.getId() == null) return;
                new AlertDialog.Builder(MensagensActivity.this)
                        .setTitle("Excluir Contato")
                        .setMessage("Deseja remover " + contato.getNome() + " da sua lista de contatos?")
                        .setPositiveButton("Excluir", (d, w) -> deletarContato(contato.getId()))
                        .setNegativeButton("Cancelar", null)
                        .show();
            }

            @Override
            public void onSosChecked(Contato contato, boolean isChecked) {
                if (contato.getId() == null) return;
                ApiClient.getApiService().atualizarSosContato(contato.getId(), isChecked).enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (!isFinishing() && response.isSuccessful()) {
                            Toast.makeText(MensagensActivity.this,
                                    isChecked ? "SOS ativado para " + contato.getNome() : "SOS desativado para " + contato.getNome(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        if (!isFinishing()) {
                            Toast.makeText(MensagensActivity.this, "Erro de conexão.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
        binding.rvConversas.setAdapter(adapter);
    }

    private void configurarListeners() {
        binding.btnVoltarMensagens.setOnClickListener(v -> finish());
        binding.btnAdicionarContatoMensagens.setOnClickListener(v -> abrirDialogEnviarSolicitacao());

        binding.etPesquisarConversa.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                aplicarFiltroLista();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chipGroupFiltros.setOnCheckedStateChangeListener((group, checkedIds) -> aplicarFiltroLista());
    }

    private void aplicarFiltroLista() {
        String termo = binding.etPesquisarConversa.getText() != null
                ? binding.etPesquisarConversa.getText().toString().trim().toLowerCase(Locale.ROOT)
                : "";

        boolean apenasSos = binding.chipCirculos.isChecked();

        List<Contato> filtrados = new ArrayList<>();
        for (Contato c : todosContatos) {
            if (apenasSos && !c.isSos()) continue;
            if (!termo.isEmpty()) {
                String nome = c.getNome() != null ? c.getNome().toLowerCase(Locale.ROOT) : "";
                String tel = c.getTelefone() != null ? c.getTelefone().toLowerCase(Locale.ROOT) : "";
                if (!nome.contains(termo) && !tel.contains(termo)) continue;
            }
            filtrados.add(c);
        }
        adapter.submitList(filtrados);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (usuarioIdLogado != -1L) {
            handlerAtualizacao.removeCallbacks(atualizadorRunnable);
            handlerAtualizacao.post(atualizadorRunnable);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handlerAtualizacao.removeCallbacks(atualizadorRunnable);
    }

    private void carregarContatosDaApi() {
        ApiClient.getApiService().listarContatos(usuarioIdLogado).enqueue(new Callback<List<Contato>>() {
            @Override
            public void onResponse(@NonNull Call<List<Contato>> call, @NonNull Response<List<Contato>> response) {
                if (isFinishing()) return;
                if (response.isSuccessful() && response.body() != null) {
                    todosContatos.clear();
                    todosContatos.addAll(response.body());
                    aplicarFiltroLista();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Contato>> call, @NonNull Throwable t) {}
        });
    }

    private void deletarContato(Long contatoId) {
        ApiClient.getApiService().deletarContato(contatoId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (isFinishing()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(MensagensActivity.this, "Contato excluído!", Toast.LENGTH_SHORT).show();
                    carregarContatosDaApi();
                } else {
                    Toast.makeText(MensagensActivity.this, "Erro ao excluir (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isFinishing()) {
                    Toast.makeText(MensagensActivity.this, "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void abrirDialogEnviarSolicitacao() {
        if (usuarioIdLogado == -1L) {
            Toast.makeText(this, "Usuário não identificado.", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etIdentificador = new EditText(this);
        etIdentificador.setHint("Digite o e-mail ou telefone");
        etIdentificador.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        layout.addView(etIdentificador);

        new AlertDialog.Builder(this)
                .setTitle("Adicionar Contato")
                .setMessage("Informe o e-mail ou telefone cadastrado da pessoa:")
                .setView(layout)
                .setPositiveButton("Enviar Solicitação", (dialog, which) -> {
                    String identificador = etIdentificador.getText().toString().trim();
                    if (identificador.isEmpty()) {
                        Toast.makeText(this, "Digite um e-mail ou telefone.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ApiClient.getApiService()
                            .enviarSolicitacaoContato(usuarioIdLogado, identificador)
                            .enqueue(new Callback<ResponseBody>() {
                                @Override
                                public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                                    if (isFinishing()) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(MensagensActivity.this, "Solicitação enviada!", Toast.LENGTH_LONG).show();
                                    } else {
                                        String erroMsg = "Usuário não encontrado ou já solicitado.";
                                        try {
                                            if (response.errorBody() != null) erroMsg = response.errorBody().string();
                                        } catch (Exception ignored) {}
                                        Toast.makeText(MensagensActivity.this, erroMsg, Toast.LENGTH_LONG).show();
                                    }
                                }

                                @Override
                                public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                                    if (!isFinishing()) {
                                        Toast.makeText(MensagensActivity.this, "Erro de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void verificarSolicitacoesPendentes() {
        if (dialogoSolicitacaoAberto) return;

        ApiClient.getApiService().listarSolicitacoesPendentes(usuarioIdLogado).enqueue(new Callback<List<SolicitacaoContatoDTO>>() {
            @Override
            public void onResponse(@NonNull Call<List<SolicitacaoContatoDTO>> call, @NonNull Response<List<SolicitacaoContatoDTO>> response) {
                if (isFinishing() || dialogoSolicitacaoAberto) return;

                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    for (SolicitacaoContatoDTO sol : response.body()) {
                        if (sol.getIdSolicitacao() != null && !solicitacoesJaExibidas.contains(sol.getIdSolicitacao())) {
                            solicitacoesJaExibidas.add(sol.getIdSolicitacao());
                            mostrarDialogSolicitacaoRecebida(sol);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<SolicitacaoContatoDTO>> call, @NonNull Throwable t) {}
        });
    }

    private void mostrarDialogSolicitacaoRecebida(SolicitacaoContatoDTO sol) {
        if (isFinishing()) return;
        dialogoSolicitacaoAberto = true;

        String info = (sol.getTelefoneRemetente() != null && !sol.getTelefoneRemetente().isEmpty())
                ? sol.getTelefoneRemetente()
                : sol.getEmailRemetente();

        new AlertDialog.Builder(this)
                .setTitle("Solicitação de Contato")
                .setMessage(sol.getNomeRemetente() + " (" + info + ") quer adicionar você como contato.\n\nDeseja aceitar?")
                .setCancelable(false)
                .setPositiveButton("Aceitar", (dialog, which) -> {
                    dialogoSolicitacaoAberto = false;
                    responderSolicitacao(sol.getIdSolicitacao(), true);
                })
                .setNegativeButton("Recusar", (dialog, which) -> {
                    dialogoSolicitacaoAberto = false;
                    responderSolicitacao(sol.getIdSolicitacao(), false);
                })
                .show();
    }

    private void responderSolicitacao(Long idSolicitacao, boolean aceitar) {
        Call<Void> chamada = aceitar
                ? ApiClient.getApiService().aceitarSolicitacaoContato(idSolicitacao)
                : ApiClient.getApiService().recusarSolicitacaoContato(idSolicitacao);

        chamada.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (isFinishing()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(MensagensActivity.this,
                            aceitar ? "Contato adicionado!" : "Solicitação recusada.",
                            Toast.LENGTH_SHORT).show();
                    carregarContatosDaApi();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {}
        });
    }
}
