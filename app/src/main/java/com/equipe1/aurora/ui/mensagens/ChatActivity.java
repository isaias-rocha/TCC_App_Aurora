package com.equipe1.aurora.ui.mensagens;

import android.os.Bundle;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatActivity extends AppCompatActivity {

    private ActivityChatBinding binding;
    private final List<MensagemItem> listaMensagens = new ArrayList<>();
    private MensagemAdapter adapter;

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

        // Mensagem inicial de boas-vindas do contato
        String horaAtual = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        listaMensagens.add(new MensagemItem(MensagemItem.TIPO_RECEBIDA, "Olá! Como posso ajudar?", horaAtual));

        adapter = new MensagemAdapter(listaMensagens);
        binding.rvMensagens.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMensagens.setAdapter(adapter);

        binding.btnVoltarMensagens.setOnClickListener(v -> finish());

        binding.btnEnviarMensagem.setOnClickListener(v -> {
            String texto = binding.etMensagemChat.getText() != null
                    ? binding.etMensagemChat.getText().toString().trim()
                    : "";
            if (texto.isEmpty()) return;

            String hora = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            listaMensagens.add(new MensagemItem(MensagemItem.TIPO_ENVIADA, texto, hora));
            adapter.notifyItemInserted(listaMensagens.size() - 1);
            binding.rvMensagens.scrollToPosition(listaMensagens.size() - 1);
            binding.etMensagemChat.setText("");
        });

        binding.btnAnexarChat.setOnClickListener(v -> {
            String hora = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            listaMensagens.add(new MensagemItem(MensagemItem.TIPO_LOCALIZACAO, "Localização atual compartilhada", hora));
            adapter.notifyItemInserted(listaMensagens.size() - 1);
            binding.rvMensagens.scrollToPosition(listaMensagens.size() - 1);
            Toast.makeText(this, "Localização compartilhada no chat!", Toast.LENGTH_SHORT).show();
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
