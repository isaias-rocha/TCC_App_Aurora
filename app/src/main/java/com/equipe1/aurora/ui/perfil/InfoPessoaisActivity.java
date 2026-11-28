package com.equipe1.aurora.ui.perfil;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.equipe1.aurora.R;
import com.equipe1.aurora.databinding.ActivityInfoPessoaisBinding;
import com.equipe1.aurora.infra.dto.UsuarioDto;
import com.equipe1.aurora.rede.api.ApiClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InfoPessoaisActivity extends AppCompatActivity {

    private ActivityInfoPessoaisBinding binding;
    private SharedPreferences prefs;
    private String fotoBase64Selecionada = "";

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null && binding != null) {
                    String dataUri = converterImagemParaBase64Compacto(uri);
                    if (dataUri != null) {
                        fotoBase64Selecionada = dataUri;
                        Glide.with(this)
                                .load(dataUri)
                                .diskCacheStrategy(DiskCacheStrategy.NONE)
                                .skipMemoryCache(true)
                                .circleCrop()
                                .into(binding.imgFotoPerfil);
                        Toast.makeText(this, "Foto pronta! Clique em Salvar alterações.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Erro ao processar a imagem escolhida.", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityInfoPessoaisBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = getSharedPreferences("AuroraPrefs", Context.MODE_PRIVATE);

        ViewCompat.setOnApplyWindowInsetsListener(binding.personalInfo, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomPadding = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding);
            return windowInsets;
        });

        carregarDadosPerfil();
        configurarListeners();
    }

    private void carregarDadosPerfil() {
        String nome = prefs.getString("usuarioNome_logado", "Não informado");
        String email = prefs.getString("usuarioEmail_logado", "Não informado");
        String telefone = prefs.getString("usuarioTelefone_logado", "Não informado");
        String fotoUrl = prefs.getString("usuarioFotoUrl_logado", "");

        binding.tvTituloPessoal.setText("Meu Perfil");
        binding.tvSubtitulo.setText("Toque na foto para alterá-la. Os demais dados são apenas para consulta.");

        // Preenche e bloqueia edição de Nome, E-mail e Telefone
        binding.etNomePessoal.setText(nome);
        bloquearCampo(binding.etNomePessoal);

        binding.etEmailPessoal.setText(email);
        bloquearCampo(binding.etEmailPessoal);

        binding.etTelefonePessoal.setText(telefone);
        bloquearCampo(binding.etTelefonePessoal);

        // Oculta campos de senha
        binding.tilSenha.setVisibility(View.GONE);
        binding.tilConfirmarSenha.setVisibility(View.GONE);

        if (fotoUrl != null && !fotoUrl.trim().isEmpty()) {
            fotoBase64Selecionada = fotoUrl;
            Glide.with(this)
                    .load(fotoUrl)
                    .placeholder(R.drawable.ic_perfil2)
                    .error(R.drawable.ic_perfil2)
                    .circleCrop()
                    .into(binding.imgFotoPerfil);
        } else {
            binding.imgFotoPerfil.setImageResource(R.drawable.ic_perfil2);
        }
    }

    private void bloquearCampo(com.google.android.material.textfield.TextInputEditText campo) {
        campo.setEnabled(false);
        campo.setFocusable(false);
        campo.setClickable(false);
        campo.setCursorVisible(false);
    }

    private void configurarListeners() {
        binding.btnVoltar.setOnClickListener(v -> finish());
        binding.imgFotoPerfil.setOnClickListener(v -> abrirSeletorDeFoto());
        binding.cardAlterarFotoPerfil.setOnClickListener(v -> abrirSeletorDeFoto());
        binding.btnSalvarInformacoes.setOnClickListener(v -> salvarFotoNoServidor());
    }

    private void abrirSeletorDeFoto() {
        pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void salvarFotoNoServidor() {
        if (fotoBase64Selecionada == null || fotoBase64Selecionada.isEmpty()) {
            Toast.makeText(this, "Selecione uma foto antes de salvar.", Toast.LENGTH_SHORT).show();
            return;
        }

        Long usuarioId = prefs.getLong("usuarioId_logado", prefs.getLong("usuariosId_logado", -1L));
        if (usuarioId == -1L) {
            Toast.makeText(this, "Usuário não identificado. Faça login novamente.", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.btnSalvarInformacoes.setEnabled(false);
        binding.btnSalvarInformacoes.setText("Salvando...");

        Map<String, String> payload = new HashMap<>();
        payload.put("fotoUrl", fotoBase64Selecionada);

        ApiClient.getApiService().atualizarFotoPerfil(usuarioId, payload).enqueue(new Callback<UsuarioDto>() {
            @Override
            public void onResponse(@NonNull Call<UsuarioDto> call, @NonNull Response<UsuarioDto> response) {
                binding.btnSalvarInformacoes.setEnabled(true);
                binding.btnSalvarInformacoes.setText("Salvar alterações");

                if (response.isSuccessful()) {
                    prefs.edit().putString("usuarioFotoUrl_logado", fotoBase64Selecionada).apply();
                    Toast.makeText(InfoPessoaisActivity.this, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(InfoPessoaisActivity.this, "Erro ao salvar foto (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<UsuarioDto> call, @NonNull Throwable t) {
                binding.btnSalvarInformacoes.setEnabled(true);
                binding.btnSalvarInformacoes.setText("Salvar alterações");
                Toast.makeText(InfoPessoaisActivity.this, "Falha de conexão: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String converterImagemParaBase64Compacto(Uri uriOrigem) {
        try (InputStream in = getContentResolver().openInputStream(uriOrigem)) {
            if (in == null) return null;
            Bitmap original = BitmapFactory.decodeStream(in);
            if (original == null) return null;

            // Redimensiona proporcionalmente para no máximo 256px para ficar leve no MySQL e no Mapa
            int maxDim = 256;
            int largura = original.getWidth();
            int altura = original.getHeight();
            float escala = Math.min((float) maxDim / largura, (float) maxDim / altura);
            Bitmap redimensionada = (escala < 1f)
                    ? Bitmap.createScaledBitmap(original, Math.round(largura * escala), Math.round(altura * escala), true)
                    : original;

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            redimensionada.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            String base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
            return "data:image/jpeg;base64," + base64;
        } catch (Exception e) {
            return null;
        }
    }
}
