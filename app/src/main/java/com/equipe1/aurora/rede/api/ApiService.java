package com.equipe1.aurora.rede.api;

import com.equipe1.aurora.domain.model.AlertaSos;
import com.equipe1.aurora.domain.model.AreaRisco;
import com.equipe1.aurora.domain.model.BairroPoligono;
import com.equipe1.aurora.domain.model.Circulo;
import com.equipe1.aurora.domain.model.Contato;
import com.equipe1.aurora.domain.model.MembroMapaDTO;
import com.equipe1.aurora.domain.model.OcorrenciaCrime;
import com.equipe1.aurora.domain.model.SolicitacaoContatoDTO;
import com.equipe1.aurora.infra.dto.ConsultaResponseDto;
import com.equipe1.aurora.infra.dto.DispositivoDto;
import com.equipe1.aurora.infra.dto.EnviarMensagemRequest;
import com.equipe1.aurora.infra.dto.MensagemDto;
import com.equipe1.aurora.infra.dto.TelemetriaDispositivoDto;
import com.equipe1.aurora.infra.dto.UsuarioDto;
import com.equipe1.aurora.infra.dto.ViaCepResponseDto;
import com.equipe1.aurora.infra.local.entity.AlertaSosEntity;

import java.util.List;
import java.util.Map;

import okhttp3.ResponseBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

public interface ApiService {

    @GET
    Call<ViaCepResponseDto> buscarEnderecoPorCep(@Url String url);

    // =========================================================================
    // BLOCO 1: AUTENTICAÇÃO DE USUÁRIOS
    // =========================================================================
    @POST("api/auth/cadastro")
    Call<UsuarioDto> cadastrarUsuario(@Body UsuarioDto usuario);

    @POST("api/auth/login")
    Call<UsuarioDto> realizarLoginApi(@Body UsuarioDto usuario);

    @PUT("api/usuarios/{id}/foto")
    Call<UsuarioDto> atualizarFotoPerfil(
            @Path("id") Long usuarioId,
            @Body Map<String, String> body
    );

    // =========================================================================
    // BLOCO 2: CONSULTA DE DISPOSITIVOS E RASTREAMENTO GPS (ESP32 / OFFLINE)
    // =========================================================================
    @Headers("X-API-Key: equipe01-aurora")
    @GET("consultar.php")
    Call<ConsultaResponseDto> consultarDispositivos(
            @Query("limite") Integer limite,
            @Query("ordem") String ordem
    );

    @Headers("X-API-Key: equipe01-aurora")
    @GET("consultar.php")
    Call<ConsultaResponseDto> consultarDispositivoPorUid(
            @Query("device_uid") String deviceUid,
            @Query("sos") Boolean sos,
            @Query("limite") Integer limite
    );

    @Headers("X-API-Key: equipe01-aurora")
    @POST("sincronizar_sos.php")
    Call<Void> sincronizarAlertaOffline(@Body AlertaSosEntity alerta);

    // =========================================================================
    // BLOCO 3: GESTÃO DE CONTATOS E SOLICITAÇÕES
    // =========================================================================
    @POST("api/contatos/solicitar")
    Call<okhttp3.ResponseBody> enviarSolicitacaoContato(
            @Query("remetenteId") Long remetenteId,
            @Query("identificador") String identificador
    );

    @GET("api/contatos/solicitacoes/{usuarioId}")
    Call<List<SolicitacaoContatoDTO>> listarSolicitacoesPendentes(@Path("usuarioId") Long usuarioId);

    @POST("api/contatos/solicitacoes/{idSolicitacao}/aceitar")
    Call<Void> aceitarSolicitacaoContato(@Path("idSolicitacao") Long idSolicitacao);

    @POST("api/contatos/solicitacoes/{idSolicitacao}/recusar")
    Call<Void> recusarSolicitacaoContato(@Path("idSolicitacao") Long idSolicitacao);

    @GET("api/contatos/{usuarioId}")
    Call<List<Contato>> listarContatos(@Path("usuarioId") Long usuarioId);

    @DELETE("api/contatos/{id}")
    Call<Void> deletarContato(@Path("id") Long contatoId);

    @PUT("api/contatos/{id}/sos")
    Call<Void> atualizarSosContato(
            @Path("id") Long contatoId,
            @Query("isSos") boolean isSos
    );

    // =========================================================================
    // BLOCO 4: ÁREAS DE RISCO, POLÍGONOS E MAPAS
    // =========================================================================
    @GET("api/riscos")
    Call<List<AreaRisco>> listarRiscos();

    @GET("api/mapa/bairros")
    Call<List<BairroPoligono>> listarBairros();

    @GET("api/mapa/crimes")
    Call<List<OcorrenciaCrime>> listarCrimes();

    @POST("api/mapa/crimes")
    Call<OcorrenciaCrime> registrarCrime(@Body OcorrenciaCrime novaOcorrencia);

    // =========================================================================
    // BLOCO 5: CÍRCULOS FAMILIARES (CirculoSosController)
    // =========================================================================
    @POST("api/circulos")
    Call<Circulo> criarCirculo(
            @Query("usuarioId") Long usuarioId,
            @Query("nome") String nome
    );

    @POST("api/circulos/entrar")
    Call<Void> entrarNoCirculo(
            @Query("usuarioId") Long usuarioId,
            @Query("codigo") String codigo
    );

    @GET("api/circulos/{usuarioId}/membros")
    Call<List<MembroMapaDTO>> listarMembrosCirculos(@Path("usuarioId") Long usuarioId);

    @DELETE("api/circulos/{idCirculo}/membros/{membroUsuarioId}")
    Call<Void> removerMembroCirculo(
            @Path("idCirculo") Long idCirculo,
            @Path("membroUsuarioId") Long membroUsuarioId,
            @Query("adminId") Long adminId
    );

    @DELETE("api/circulos/{idCirculo}/sair")
    Call<Void> sairDoCirculo(
            @Path("idCirculo") Long idCirculo,
            @Query("usuarioId") Long usuarioId
    );

    @POST("api/contatos/marcar-membro")
    Call<Contato> marcarMembroComoContatoEmergencia(
            @Query("usuarioId") Long usuarioId,
            @Query("membroUsuarioId") Long membroUsuarioId
    );

    // =========================================================================
    // BLOCO 6: LOCALIZAÇÃO EM TEMPO REAL E ALERTAS SOS (CirculoSosController)
    // =========================================================================
    @POST("api/localizacao")
    Call<Void> enviarLocalizacao(
            @Query("usuarioId") Long usuarioId,
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("sos") boolean sos
    );

    @POST("api/sos/acionar")
    Call<AlertaSos> acionarSos(
            @Query("usuarioId") Long usuarioId,
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("origem") String origem
    );

    @PUT("api/sos/{idAlerta}/encerrar")
    Call<AlertaSos> encerrarSos(@Path("idAlerta") Long idAlerta);

    @GET("api/sos/historico/{usuarioId}")
    Call<List<AlertaSos>> obterHistoricoSos(@Path("usuarioId") Long usuarioId);

    @GET("api/sos/meu-ativo/{usuarioId}")
    Call<List<AlertaSos>> buscarMeuAlertaSosAtivo(@Path("usuarioId") Long usuarioId);

    @GET("api/sos/ativos/{usuarioId}")
    Call<List<AlertaSos>> buscarAlertasSosAtivos(@Path("usuarioId") Long usuarioId);

    // =========================================================================
    // BLOCO 7: MENSAGENS E CHAT EM TEMPO REAL
    // =========================================================================
    @POST("api/mensagens/enviar")
    Call<MensagemDto> enviarMensagemChat(@Body EnviarMensagemRequest request);

    @GET("api/mensagens/historico")
    Call<List<MensagemDto>> obterHistoricoChat(
            @Query("u1") Long usuario1Id,
            @Query("u2") Long usuario2Id
    );

    @PUT("api/mensagens/ler")
    Call<Void> marcarMensagensComoLidas(
            @Query("remetenteId") Long remetenteId,
            @Query("destinatarioId") Long destinatarioId
    );

    // =========================================================================
    // BLOCO 8: DISPOSITIVO EMBARCADO (ESP32 BLE -> SPRING BOOT)
    // =========================================================================
    @POST("api/dispositivos/vincular")
    Call<Void> vincularDispositivo(
            @Query("usuarioId") Long usuarioId,
            @Query("macAddress") String macAddress,
            @Query("nome") String nome
    );

    @POST("api/dispositivos/telemetria")
    Call<Void> enviarTelemetriaDispositivo(@Body TelemetriaDispositivoDto dto);


}