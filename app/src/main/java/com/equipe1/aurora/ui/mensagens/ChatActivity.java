package com.equipe1.aurora.ui.mensagens;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.equipe1.aurora.R;
import com.equipe1.aurora.databinding.ActivityChatBinding;
import com.equipe1.aurora.databinding.ItemMensagemEnviadaBinding;
import com.equipe1.aurora.databinding.ItemMensagemLocalizacaoBinding;
import com.equipe1.aurora.databinding.ItemMensagemRecebidaBinding;
import com.equipe1.aurora.infra.dto.EnviarMensagemRequest;
import com.equipe1.aurora.infra.dto.MensagemDto;
import com.equipe1.aurora.rede.api.ApiClient;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends AppCompatActivity {

    private ActivityChatBinding binding;
    private final List<MensagemItem> listaMensagens = new ArrayList<>();
    private MensagemAdapter adapter;

    private Long usuarioIdLogado = -1L;
    private Long contatoId = -1L;

    private final Handler handlerAtualizacaoChat = new Handler(Looper.getMainLooper());
    private final Runnable atualizadorChatRunnable = new Runnable() {
        @Override
        public void run() {
            carregarHistoricoChatDaApi();
            handlerAtualizacaoChat.postDelayed(this, 3000L); // Atualiza a cada 3 segundos
        }
    };

    public static class MensagemItem {
        public static final int TIPO_ENVIADA = 0;
        public static final int TIPO_RECEBIDA = 1;
        public static final int TIPO_LOCALIZACAO = 2;

        public final int tipo;
        public final String texto;
        public final String hora;

        public MensagemItem(int tipo, String texto, String hora) {
            this.tipo = tipo;
            this.texto = texto;
            this.hora = hora;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Habilita Edge-to-Edge dinâmico para a barra de input no teclado
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            androidx.core.graphics.Insets imeInsets = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime());
            androidx.core.graphics.Insets sysInsets = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());

            int bottomInset = imeInsets.bottom > 0 ? imeInsets.bottom : sysInsets.bottom;
            binding.containerInputChat.setPadding(
                    binding.containerInputChat.getPaddingLeft(),
                    binding.containerInputChat.getPaddingTop(),
                    binding.containerInputChat.getPaddingRight(),
                    bottomInset > 0 ? bottomInset : 24
            );
            return insets;
        });

        SharedPreferences prefs = getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        usuarioIdLogado = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));

        contatoId = getIntent().getLongExtra("CONTATO_ID", -1L);
        String nomeContato = getIntent().getStringExtra("CONTATO_NOME");
        String telefoneContato = getIntent().getStringExtra("CONTATO_TELEFONE");
        String fotoContato = getIntent().getStringExtra("CONTATO_FOTO");
        boolean isSos = getIntent().getBooleanExtra("CONTATO_IS_SOS", false);

        binding.tvNomeChat.setText(nomeContato != null ? nomeContato : "Contato");
        binding.tvStatusChat.setText(isSos ? "Contato de Emergência • Online" : (telefoneContato != null ? telefoneContato : "Online"));

        if (fotoContato != null && !fotoContato.trim().isEmpty()) {
            binding.ivAvatarChat.setPadding(0, 0, 0, 0);
            Glide.with(this)
                    .load(fotoContato)
                    .placeholder(R.drawable.ic_perfil2)
                    .error(R.drawable.ic_perfil2)
                    .circleCrop()
                    .into(binding.ivAvatarChat);
        }

        adapter = new MensagemAdapter(listaMensagens);
        binding.rvMensagens.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMensagens.setAdapter(adapter);

        binding.btnVoltarMensagens.setOnClickListener(v -> finish());

        binding.btnEnviarMensagem.setOnClickListener(v -> {
            String texto = binding.etMensagemChat.getText() != null
                    ? binding.etMensagemChat.getText().toString().trim()
                    : "";
            if (texto.isEmpty()) return;

            enviarMensagemParaApi(texto, "TEXTO");
            binding.etMensagemChat.setText("");
        });

        binding.btnAnexarChat.setOnClickListener(v -> {
            enviarMensagemParaApi("Localização atual compartilhada", "LOCALIZACAO");
            Toast.makeText(this, "Localização compartilhada no chat!", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        handlerAtualizacaoChat.removeCallbacks(atualizadorChatRunnable);
        handlerAtualizacaoChat.post(atualizadorChatRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handlerAtualizacaoChat.removeCallbacks(atualizadorChatRunnable);
    }

    private void carregarHistoricoChatDaApi() {
        if (usuarioIdLogado == -1L || contatoId == -1L) return;

        ApiClient.getApiService().obterHistoricoChat(usuarioIdLogado, contatoId)
                .enqueue(new Callback<List<MensagemDto>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<MensagemDto>> call, @NonNull Response<List<MensagemDto>> response) {
                        if (isFinishing() || isDestroyed()) return;

                        if (response.isSuccessful() && response.body() != null) {
                            List<MensagemDto> dtos = response.body();
                            int tamanhoAnterior = listaMensagens.size();

                            listaMensagens.clear();
                            for (MensagemDto dto : dtos) {
                                int tipo;
                                if ("LOCALIZACAO".equalsIgnoreCase(dto.getTipoMensagem())) {
                                    tipo = MensagemItem.TIPO_LOCALIZACAO;
                                } else if (usuarioIdLogado.equals(dto.getUsuarioId())) {
                                    tipo = MensagemItem.TIPO_ENVIADA;
                                } else {
                                    tipo = MensagemItem.TIPO_RECEBIDA;
                                }

                                String hora = dto.getHoraFormatada() != null ? dto.getHoraFormatada() : "agora";
                                String texto = dto.getTexto() != null ? dto.getTexto() : "";
                                listaMensagens.add(new MensagemItem(tipo, texto, hora));
                            }

                            adapter.notifyDataSetChanged();
                            if (listaMensagens.size() > tamanhoAnterior) {
                                binding.rvMensagens.scrollToPosition(listaMensagens.size() - 1);
                            }
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<MensagemDto>> call, @NonNull Throwable t) {}
                });
    }

    private void enviarMensagemParaApi(String texto, String tipoMensagem) {
        if (usuarioIdLogado == -1L || contatoId == -1L) {
            String horaAtual = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            int tipo = "LOCALIZACAO".equals(tipoMensagem) ? MensagemItem.TIPO_LOCALIZACAO : MensagemItem.TIPO_ENVIADA;
            listaMensagens.add(new MensagemItem(tipo, texto, horaAtual));
            adapter.notifyItemInserted(listaMensagens.size() - 1);
            binding.rvMensagens.scrollToPosition(listaMensagens.size() - 1);
            return;
        }

        EnviarMensagemRequest req = new EnviarMensagemRequest(usuarioIdLogado, contatoId, texto, tipoMensagem);

        ApiClient.getApiService().enviarMensagemChat(req).enqueue(new Callback<MensagemDto>() {
            @Override
            public void onResponse(@NonNull Call<MensagemDto> call, @NonNull Response<MensagemDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    carregarHistoricoChatDaApi();
                }
            }

            @Override
            public void onFailure(@NonNull Call<MensagemDto> call, @NonNull Throwable t) {
                if (!isFinishing()) {
                    Toast.makeText(ChatActivity.this, "Erro de conexão ao enviar mensagem", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private static class MensagemAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<MensagemItem> mensagens;

        MensagemAdapter(List<MensagemItem> mensagens) {
            this.mensagens = mensagens;
        }

        @Override
        public int getItemViewType(int position) {
            return mensagens.get(position).tipo;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            if (viewType == MensagemItem.TIPO_RECEBIDA) {
                ItemMensagemRecebidaBinding b = ItemMensagemRecebidaBinding.inflate(inflater, parent, false);
                return new RecebidaViewHolder(b);
            } else if (viewType == MensagemItem.TIPO_LOCALIZACAO) {
                ItemMensagemLocalizacaoBinding b = ItemMensagemLocalizacaoBinding.inflate(inflater, parent, false);
                return new LocalizacaoViewHolder(b);
            } else {
                ItemMensagemEnviadaBinding b = ItemMensagemEnviadaBinding.inflate(inflater, parent, false);
                return new EnviadaViewHolder(b);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            MensagemItem item = mensagens.get(position);
            if (holder instanceof EnviadaViewHolder) {
                EnviadaViewHolder h = (EnviadaViewHolder) holder;
                h.binding.tvTextoMsgEnviada.setText(item.texto);
                h.binding.tvHoraMsgEnviada.setText(item.hora);
            } else if (holder instanceof RecebidaViewHolder) {
                RecebidaViewHolder h = (RecebidaViewHolder) holder;
                h.binding.tvTextoMsgRecebida.setText(item.texto);
                h.binding.tvHoraMsgRecebida.setText(item.hora);
            } else if (holder instanceof LocalizacaoViewHolder) {
                LocalizacaoViewHolder h = (LocalizacaoViewHolder) holder;
                h.binding.tvHoraLocalizacao.setText(item.hora);
                h.binding.cardMsgLocalizacao.setOnClickListener(v ->
                        Toast.makeText(v.getContext(), "Abrindo mapa na localização compartilhada...", Toast.LENGTH_SHORT).show()
                );
            }
        }

        @Override
        public int getItemCount() {
            return mensagens.size();
        }

        static class EnviadaViewHolder extends RecyclerView.ViewHolder {
            final ItemMensagemEnviadaBinding binding;
            EnviadaViewHolder(ItemMensagemEnviadaBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }

        static class RecebidaViewHolder extends RecyclerView.ViewHolder {
            final ItemMensagemRecebidaBinding binding;
            RecebidaViewHolder(ItemMensagemRecebidaBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }

        static class LocalizacaoViewHolder extends RecyclerView.ViewHolder {
            final ItemMensagemLocalizacaoBinding binding;
            LocalizacaoViewHolder(ItemMensagemLocalizacaoBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
