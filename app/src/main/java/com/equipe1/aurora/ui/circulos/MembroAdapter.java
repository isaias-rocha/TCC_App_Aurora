package com.equipe1.aurora.ui.circulos;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.equipe1.aurora.R;
import com.equipe1.aurora.domain.model.Membro;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class MembroAdapter extends RecyclerView.Adapter<MembroAdapter.VH> {
    public interface OnMembroClick { void onClick(Membro m); }
    private final List<Membro> itens = new ArrayList<>();
    private final OnMembroClick listener;

    public MembroAdapter(OnMembroClick listener) { this.listener = listener; }

    public void submit(List<Membro> novos) {
        itens.clear();
        itens.addAll(novos);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_membro, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Membro m = itens.get(position);

        Context ctx = h.itemView.getContext();
        SharedPreferences prefs = ctx.getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);
        Long usuarioIdLogado = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));
        String fotoUrlLogado = prefs.getString("usuarioFotoUrl_logado", "");

        String fotoUrlFinal = (m.fotoUrl != null && !m.fotoUrl.trim().isEmpty()) ? m.fotoUrl : "";
        if (fotoUrlFinal.isEmpty() && usuarioIdLogado != -1L && usuarioIdLogado.equals(m.idUsuario)) {
            fotoUrlFinal = fotoUrlLogado;
        }

        if (fotoUrlFinal != null && !fotoUrlFinal.trim().isEmpty()) {
            h.imgAvatar.setVisibility(View.VISIBLE);
            h.tvAvatar.setVisibility(View.GONE);
            Glide.with(ctx)
                    .load(fotoUrlFinal)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .circleCrop()
                    .into(h.imgAvatar);
        } else {
            h.imgAvatar.setVisibility(View.GONE);
            h.tvAvatar.setVisibility(View.VISIBLE);
            h.tvAvatar.setText(m.iniciais());
        }

        h.nome.setText(m.nome);
        h.status.setText(m.status);
        h.bateria.setText(m.bateria + "%");

        // TalkBack: lê a linha inteira de uma vez e anuncia "Ver no mapa" como ação do toque duplo
        h.itemView.setContentDescription(
                m.nome + ", " + m.status + ", bateria em " + m.bateria + " por cento");
        ViewCompat.replaceAccessibilityAction(h.itemView,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                "Ver no mapa", null);

        h.itemView.setOnClickListener(v -> listener.onClick(m));
    }

    @Override public int getItemCount() { return itens.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final ShapeableImageView imgAvatar;
        final TextView tvAvatar, nome, status, bateria;
        VH(@NonNull View v) {
            super(v);
            imgAvatar = v.findViewById(R.id.imgAvatar);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            nome = v.findViewById(R.id.tvNomeMembro);
            status = v.findViewById(R.id.tvStatusMembro);
            bateria = v.findViewById(R.id.tvBateria);
        }
    }
}
