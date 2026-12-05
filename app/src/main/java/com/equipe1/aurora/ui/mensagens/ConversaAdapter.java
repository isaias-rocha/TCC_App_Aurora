package com.equipe1.aurora.ui.mensagens;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.equipe1.aurora.R;
import com.equipe1.aurora.databinding.ItemConversaBinding;
import com.equipe1.aurora.domain.model.Contato;

import java.util.ArrayList;
import java.util.List;

public class ConversaAdapter extends RecyclerView.Adapter<ConversaAdapter.ConversaViewHolder> {

    public interface OnConversaListener {
        void onCardClick(Contato contato);
        void onDeleteClick(Contato contato);
        void onSosChecked(Contato contato, boolean isChecked);
    }

    private final List<Contato> itens = new ArrayList<>();
    private final OnConversaListener listener;

    public ConversaAdapter(OnConversaListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Contato> novaLista) {
        itens.clear();
        if (novaLista != null) {
            itens.addAll(novaLista);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ConversaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemConversaBinding binding = ItemConversaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ConversaViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversaViewHolder holder, int position) {
        Contato contato = itens.get(position);

        holder.binding.tvNomeConversa.setText(contato.getNome());
        String subtitulo = (contato.getTelefone() != null && !contato.getTelefone().isEmpty())
                ? contato.getTelefone()
                : "Toque para abrir o chat";
        holder.binding.tvUltimaMensagem.setText(subtitulo);

        // CheckBox SOS
        holder.binding.checkSosConversa.setOnCheckedChangeListener(null);
        holder.binding.checkSosConversa.setChecked(contato.isSos());
        holder.binding.checkSosConversa.setOnCheckedChangeListener((buttonView, isChecked) -> {
            contato.setSos(isChecked);
            if (listener != null) listener.onSosChecked(contato, isChecked);
        });

        holder.binding.tvBadgeNaoLidas.setVisibility(View.GONE);

        String fotoUrlFinal = (contato.getUrlFoto() != null && !contato.getUrlFoto().trim().isEmpty())
                ? contato.getUrlFoto()
                : "";

        if (!fotoUrlFinal.isEmpty()) {
            holder.binding.ivAvatarConversa.setVisibility(View.VISIBLE);
            holder.binding.tvAvatarConversa.setVisibility(View.GONE);
            Glide.with(holder.itemView.getContext())
                    .load(fotoUrlFinal)
                    .placeholder(R.drawable.ic_perfil2)
                    .error(R.drawable.ic_perfil2)
                    .circleCrop()
                    .into(holder.binding.ivAvatarConversa);
        } else {
            holder.binding.ivAvatarConversa.setVisibility(View.GONE);
            holder.binding.tvAvatarConversa.setVisibility(View.VISIBLE);
            holder.binding.tvAvatarConversa.setText(extrairIniciais(contato.getNome()));
        }

        // Clique no card -> abre ChatActivity
        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onCardClick(contato);
        });

        // Clique na lixeirinha -> exclui contato
        holder.binding.btnDeletarContato.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteClick(contato);
        });
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    private static String extrairIniciais(String nome) {
        if (nome == null || nome.trim().isEmpty()) return "?";
        String[] partes = nome.trim().split("\\s+");
        String a = partes[0].substring(0, 1);
        String b = partes.length > 1 ? partes[partes.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    static class ConversaViewHolder extends RecyclerView.ViewHolder {
        final ItemConversaBinding binding;

        ConversaViewHolder(ItemConversaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
