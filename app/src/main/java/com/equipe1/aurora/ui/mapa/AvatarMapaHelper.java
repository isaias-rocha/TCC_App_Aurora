package com.equipe1.aurora.ui.mapa;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

public class AvatarMapaHelper {

    /**
     * Aplica a foto de perfil (ou avatar com iniciais) no pino de um membro do círculo.
     */
    public static void aplicarAvatarNoMarcador(
            Context context,
            MapView mapa,
            Marker marker,
            String nome,
            String fotoUrl,
            int corBorda
    ) {
        int tamanhoPx = dpParaPx(context, 46);

        // 1. Define imediatamente o avatar circular com iniciais enquanto a foto carrega
        Bitmap fallback = criarAvatarIniciais(nome, tamanhoPx, corBorda);
        marker.setIcon(new BitmapDrawable(context.getResources(), fallback));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);

        if (fotoUrl == null || fotoUrl.trim().isEmpty()) return;

        // 2. Carrega a foto de perfil assincronamente via Glide e recorta em círculo
        Glide.with(context.getApplicationContext())
                .asBitmap()
                .load(fotoUrl)
                .circleCrop()
                .into(new CustomTarget<Bitmap>(tamanhoPx, tamanhoPx) {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (mapa == null) return;
                        Bitmap pinoCircular = adicionarBordaCircular(resource, tamanhoPx, corBorda);
                        marker.setIcon(new BitmapDrawable(context.getResources(), pinoCircular));
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                        mapa.invalidate();
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    /**
     * Aplica a foto de perfil do próprio usuário logado no marcador de localização atual (MyLocationNewOverlay).
     */
    public static void aplicarAvatarNoUsuarioAtual(
            Context context,
            MapView mapa,
            MyLocationNewOverlay overlayUsuario,
            String nomeUsuario,
            String fotoUrl
    ) {
        int tamanhoPx = dpParaPx(context, 48);
        int corAnelUsuario = Color.parseColor("#6C5CE7"); // Roxo Aurora

        Bitmap fallback = criarAvatarIniciais(nomeUsuario, tamanhoPx, corAnelUsuario);
        overlayUsuario.setPersonIcon(fallback);
        overlayUsuario.setPersonAnchor(0.5f, 0.5f);

        if (fotoUrl == null || fotoUrl.trim().isEmpty()) return;

        Glide.with(context.getApplicationContext())
                .asBitmap()
                .load(fotoUrl)
                .circleCrop()
                .into(new CustomTarget<Bitmap>(tamanhoPx, tamanhoPx) {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        if (mapa == null || overlayUsuario == null) return;
                        Bitmap pinoCircular = adicionarBordaCircular(resource, tamanhoPx, corAnelUsuario);
                        overlayUsuario.setPersonIcon(pinoCircular);
                        overlayUsuario.setPersonAnchor(0.5f, 0.5f);
                        mapa.invalidate();
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
    }

    private static Bitmap adicionarBordaCircular(Bitmap fotoCircular, int tamanhoPx, int corAnel) {
        Bitmap saida = Bitmap.createBitmap(tamanhoPx, tamanhoPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(saida);

        float centro = tamanhoPx / 2f;
        float raioExterno = centro;
        float larguraAnel = tamanhoPx * 0.08f;
        float raioFoto = raioExterno - larguraAnel;

        Paint paintAnel = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintAnel.setColor(corAnel);
        canvas.drawCircle(centro, centro, raioExterno, paintAnel);

        Paint paintBranco = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintBranco.setColor(Color.WHITE);
        canvas.drawCircle(centro, centro, raioExterno - (larguraAnel * 0.45f), paintBranco);

        Bitmap fotoRedimensionada = Bitmap.createScaledBitmap(fotoCircular, (int) (raioFoto * 2), (int) (raioFoto * 2), true);
        Bitmap fotoRecortada = recortarCirculo(fotoRedimensionada);
        canvas.drawBitmap(fotoRecortada, larguraAnel, larguraAnel, null);

        return saida;
    }

    private static Bitmap criarAvatarIniciais(String nome, int tamanhoPx, int corFundo) {
        Bitmap saida = Bitmap.createBitmap(tamanhoPx, tamanhoPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(saida);

        float centro = tamanhoPx / 2f;
        float bordaBranca = tamanhoPx * 0.07f;

        Paint paintBorda = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintBorda.setColor(Color.WHITE);
        canvas.drawCircle(centro, centro, centro, paintBorda);

        Paint paintFundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintFundo.setColor(corFundo);
        canvas.drawCircle(centro, centro, centro - bordaBranca, paintFundo);

        String iniciais = extrairIniciais(nome);
        Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintTexto.setColor(Color.WHITE);
        paintTexto.setTextSize(tamanhoPx * 0.36f);
        paintTexto.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paintTexto.setTextAlign(Paint.Align.CENTER);

        Paint.FontMetrics fm = paintTexto.getFontMetrics();
        float yTexto = centro - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(iniciais, centro, yTexto, paintTexto);

        return saida;
    }

    private static Bitmap recortarCirculo(Bitmap bitmap) {
        int tamanho = Math.min(bitmap.getWidth(), bitmap.getHeight());
        Bitmap output = Bitmap.createBitmap(tamanho, tamanho, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect rect = new Rect(0, 0, tamanho, tamanho);

        canvas.drawCircle(tamanho / 2f, tamanho / 2f, tamanho / 2f, paint);
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(bitmap, rect, rect, paint);
        return output;
    }

    private static String extrairIniciais(String nome) {
        if (nome == null || nome.trim().isEmpty()) return "?";
        String[] partes = nome.trim().split("\\s+");
        String a = partes[0].substring(0, 1);
        String b = partes.length > 1 ? partes[partes.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    private static int dpParaPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
