package com.equipe1.aurora.ui.contatos;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.equipe1.aurora.R;
import com.equipe1.aurora.domain.model.Contato;
import com.equipe1.aurora.domain.model.SolicitacaoContatoDTO;
import com.equipe1.aurora.rede.api.ApiClient;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ContatosFragment extends Fragment {

    private RecyclerView recyclerView;
    private ContatoAdapter contatoAdapter;
    private Button btnAdicionarContato;
    private Long usuarioIdLogado;

    private final Handler handlerAtualizacao = new Handler(Looper.getMainLooper());
    private final Set<Long> solicitacoesJaExibidas = new HashSet<>();
    private boolean dialogoSolicitacaoAberto = false;

    private final Runnable atualizadorContatosRunnable = new Runnable() {
        @Override
        public void run() {
            if (isAdded() && usuarioIdLogado != null && usuarioIdLogado != -1L) {
                carregarContatosDaApi();
                verificarSolicitacoesPendentes();
                handlerAtualizacao.postDelayed(this, 5000L); // Atualiza a cada 5 segundos
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_contatos, container, false);

        recyclerView = view.findViewById(R.id.rv_contatos);
        btnAdicionarContato = view.findViewById(R.id.btn_adicionar_contato);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        SharedPreferences prefs = requireActivity().getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        usuarioIdLogado = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));

        btnAdicionarContato.setOnClickListener(v -> abrirDialogEnviarSolicitacao());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (usuarioIdLogado != null && usuarioIdLogado != -1L) {
            handlerAtualizacao.removeCallbacks(atualizadorContatosRunnable);
            handlerAtualizacao.post(atualizadorContatosRunnable);
        } else {
            Toast.makeText(getContext(), "Erro: Usuário não identificado.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        handlerAtualizacao.removeCallbacks(atualizadorContatosRunnable);
    }

    private void carregarContatosDaApi() {
        ApiClient.getApiService().listarContatos(usuarioIdLogado).enqueue(new Callback<List<Contato>>() {
            @Override
            public void onResponse(@NonNull Call<List<Contato>> call, @NonNull Response<List<Contato>> response) {
                if (!isAdded() || getContext() == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<Contato> listaContatos = response.body();

                    contatoAdapter = new ContatoAdapter(listaContatos, new ContatoAdapter.OnContatoListener() {
                        @Override
                        public void onDeleteClick(Long id) {
                            ApiClient.getApiService().deletarContato(id).enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(getContext(), "Contato removido com sucesso!", Toast.LENGTH_SHORT).show();
                                        carregarContatosDaApi();
                                    } else {
                                        Toast.makeText(getContext(), "Erro ao remover contato.", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                                    if (isAdded() && getContext() != null) {
                                        Toast.makeText(getContext(), "Erro de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                        }

                        @Override
                        public void onSosChecked(Long id, boolean isChecked) {
                            ApiClient.getApiService().atualizarSosContato(id, isChecked).enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                                    if (isAdded() && getContext() != null && !response.isSuccessful()) {
                                        Toast.makeText(getContext(), "Erro ao atualizar Status SOS", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                                    if (isAdded() && getContext() != null) {
                                        Toast.makeText(getContext(), "Erro de conexão.", Toast.LENGTH_SHORT).show();
                                    }
                                }
                            });
                        }
                    });
                    recyclerView.setAdapter(contatoAdapter);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Contato>> call, @NonNull Throwable t) {
                // Evita flood de Toast durante atualização periódica
            }
        });
    }

    private void verificarSolicitacoesPendentes() {
        if (dialogoSolicitacaoAberto) return;

        ApiClient.getApiService().listarSolicitacoesPendentes(usuarioIdLogado).enqueue(new Callback<List<SolicitacaoContatoDTO>>() {
            @Override
            public void onResponse(@NonNull Call<List<SolicitacaoContatoDTO>> call, @NonNull Response<List<SolicitacaoContatoDTO>> response) {
                if (!isAdded() || getContext() == null || dialogoSolicitacaoAberto) return;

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
        if (!isAdded() || getContext() == null) return;
        dialogoSolicitacaoAberto = true;

        String contatoInfo = (sol.getTelefoneRemetente() != null && !sol.getTelefoneRemetente().isEmpty())
                ? sol.getTelefoneRemetente()
                : sol.getEmailRemetente();

        new AlertDialog.Builder(requireContext())
                .setTitle("Solicitação de Contato")
                .setMessage(sol.getNomeRemetente() + " (" + contatoInfo + ") quer adicionar você como contato de emergência.\n\nDeseja aceitar?")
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
                if (!isAdded() || getContext() == null) return;
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(),
                            aceitar ? "Contato aceito e adicionado à sua lista!" : "Solicitação recusada.",
                            Toast.LENGTH_SHORT).show();
                    carregarContatosDaApi();
                } else {
                    Toast.makeText(getContext(), "Erro ao responder solicitação.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // Janela simplificada: apenas 1 campo (E-mail ou Telefone)
    private void abrirDialogEnviarSolicitacao() {
        if (getContext() == null || usuarioIdLogado == null || usuarioIdLogado == -1L) {
            Toast.makeText(getContext(), "Usuário não identificado.", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        final EditText etIdentificador = new EditText(requireContext());
        etIdentificador.setHint("Digite o e-mail ou telefone");
        etIdentificador.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        layout.addView(etIdentificador);

        new AlertDialog.Builder(requireContext())
                .setTitle("Adicionar Contato")
                .setMessage("Informe o e-mail ou telefone cadastrado da pessoa para enviar uma solicitação:")
                .setView(layout)
                .setPositiveButton("Enviar Solicitação", (dialog, which) -> {
                    String identificador = etIdentificador.getText().toString().trim();
                    if (identificador.isEmpty()) {
                        Toast.makeText(getContext(), "Digite um e-mail ou telefone.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Verifica primeiro se o usuário já compartilha localização em um Círculo Familiar
                    ApiClient.getApiService().listarMembrosCirculos(usuarioIdLogado).enqueue(new Callback<List<com.equipe1.aurora.domain.model.MembroMapaDTO>>() {
                        @Override
                        public void onResponse(@NonNull Call<List<com.equipe1.aurora.domain.model.MembroMapaDTO>> call, @NonNull Response<List<com.equipe1.aurora.domain.model.MembroMapaDTO>> response) {
                            if (!isAdded() || getContext() == null) return;
                            String circuloEncontrado = null;
                            if (response.isSuccessful() && response.body() != null) {
                                for (com.equipe1.aurora.domain.model.MembroMapaDTO m : response.body()) {
                                    if (m.getNome() != null && (m.getNome().equalsIgnoreCase(identificador) || identificador.contains(m.getNome()))) {
                                        circuloEncontrado = m.getNomeCirculo() != null ? m.getNomeCirculo() : "Círculo Familiar";
                                        break;
                                    }
                                }
                            }

                            if (circuloEncontrado != null) {
                                new AlertDialog.Builder(requireContext())
                                        .setTitle("Compartilhamento Ativo")
                                        .setMessage("Você já compartilha a localização em tempo real com este usuário através do Círculo \"" + circuloEncontrado + "\".")
                                        .setPositiveButton("Entendido", null)
                                        .show();
                            } else {
                                dispararEnvioSolicitacaoContato(identificador);
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<List<com.equipe1.aurora.domain.model.MembroMapaDTO>> call, @NonNull Throwable t) {
                            dispararEnvioSolicitacaoContato(identificador);
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void dispararEnvioSolicitacaoContato(String identificador) {
        ApiClient.getApiService()
                .enviarSolicitacaoContato(usuarioIdLogado, identificador)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                        if (!isAdded() || getContext() == null) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(), "Solicitação enviada com sucesso!", Toast.LENGTH_LONG).show();
                        } else {
                            String erroMsg = "Usuário não encontrado ou já solicitado.";
                            try {
                                if (response.errorBody() != null) {
                                    erroMsg = response.errorBody().string();
                                }
                            } catch (Exception ignored) {}
                            Toast.makeText(getContext(), erroMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                        if (isAdded() && getContext() != null) {
                            Toast.makeText(getContext(), "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }
}
