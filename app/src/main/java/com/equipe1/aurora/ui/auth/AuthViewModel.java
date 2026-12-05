package com.equipe1.aurora.ui.auth;

import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Patterns;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.equipe1.aurora.domain.model.Endereco;
import com.equipe1.aurora.domain.repository.EnderecoRepository;
import com.equipe1.aurora.domain.usecase.ConsultarCepUseCase;
import com.equipe1.aurora.infra.dto.UsuarioDto;
import com.equipe1.aurora.infra.repository.EnderecoRepositoryImpl;
import com.equipe1.aurora.rede.api.ApiClient;

/**
 * AuthViewModel: O "cérebro" do fluxo de autenticação.
 *
 * Responsabilidades:
 * 1. Processar e validar todos os dados de formulários (Login, Cadastro, Esqueceu Senha, OTP).
 * 2. Gerenciar a autenticação reativa via provedores sociais (Google Sign-In).
 * 3. Manter e expor o estado da UI através de LiveData (mensagens de erro, sinais de sucesso, toasts).
 * 4. Isolar a regra de negócio das Activities (Views), garantindo que a tela apenas "reaja" às mudanças.
 */
public class AuthViewModel extends ViewModel {

    // ============================================================================================
    // 1. ESTADOS INTERNOS (MutableLiveData)
    // Usamos MutableLiveData internamente para podermos alterar (setValue) o valor dos dados.
    // Eles são declarados como 'private' para evitar que as Activities alterem os dados diretamente.
    // ============================================================================================

    // --- Estados para Login (Tradicional e Social) ---
    private final MutableLiveData<String> emailLoginError = new MutableLiveData<>();
    private final MutableLiveData<String> senhaLoginError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loginSucesso = new MutableLiveData<>();
    private final MutableLiveData<UsuarioDto> usuarioLogado = new MutableLiveData<>();

    // --- Estados para Cadastro ---
    private final MutableLiveData<String> nomeRegError = new MutableLiveData<>();
    private final MutableLiveData<String> telefoneRegError = new MutableLiveData<>();
    private final MutableLiveData<String> emailRegError = new MutableLiveData<>();
    private final MutableLiveData<String> senhaRegError = new MutableLiveData<>();
    private final MutableLiveData<String> confirmarSenhaRegError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cadastroSucesso = new MutableLiveData<>();

    // --- Estados para Endereço / ViaCEP ---
    private final MutableLiveData<String> cepRegError = new MutableLiveData<>();
    private final MutableLiveData<String> logradouroRegError = new MutableLiveData<>();
    private final MutableLiveData<String> bairroRegError = new MutableLiveData<>();
    private final MutableLiveData<String> cidadeRegError = new MutableLiveData<>();
    private final MutableLiveData<String> estadoRegError = new MutableLiveData<>();
    private final MutableLiveData<String> numeroRegError = new MutableLiveData<>();
    private final MutableLiveData<Endereco> enderecoViaCep = new MutableLiveData<>();

    // --- Estados para Recuperação de Senha e OTP ---
    private final MutableLiveData<String> emailEsqueceuError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> envioEmailSucesso = new MutableLiveData<>();
    private final MutableLiveData<String> otpError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> otpSucesso = new MutableLiveData<>();

    // --- Estado para Mensagens Gerais ---
    private final MutableLiveData<String> mensagemToast = new MutableLiveData<>();

    // Repositório e Caso de Uso para consulta de CEP
    private final EnderecoRepository enderecoRepository = new EnderecoRepositoryImpl();
    private final ConsultarCepUseCase consultarCepUseCase = new ConsultarCepUseCase(enderecoRepository);

    // ============================================================================================
    // 2. EXPOSIÇÃO PÚBLICA (LiveData - Apenas Leitura)
    // Convertemos para LiveData simples para que a Activity consiga apenas "observar" os dados,
    // sem a permissão de modificar os seus valores. É o princípio do encapsulamento no MVVM.
    // ============================================================================================

    // Getters para a tela de Login
    public LiveData<UsuarioDto> getUsuarioLogado() {
        return usuarioLogado;
    }

    public LiveData<String> getEmailLoginError() {
        return emailLoginError;
    }

    public LiveData<String> getSenhaLoginError() {
        return senhaLoginError;
    }

    public LiveData<Boolean> getLoginSucesso() {
        return loginSucesso;
    }

    // Getters para a tela de Cadastro (Dados Pessoais)
    public LiveData<String> getNomeRegError() {
        return nomeRegError;
    }

    public LiveData<String> getTelefoneRegError() {
        return telefoneRegError;
    }

    public LiveData<String> getEmailRegError() {
        return emailRegError;
    }

    public LiveData<String> getSenhaRegError() {
        return senhaRegError;
    }

    public LiveData<String> getConfirmarSenhaRegError() {
        return confirmarSenhaRegError;
    }

    public LiveData<Boolean> getCadastroSucesso() {
        return cadastroSucesso;
    }

    // Getters para a tela de Cadastro (Endereço)
    public LiveData<String> getCepRegError() {
        return cepRegError;
    }

    public LiveData<String> getLogradouroRegError() {
        return logradouroRegError;
    }

    public LiveData<String> getBairroRegError() {
        return bairroRegError;
    }

    public LiveData<String> getCidadeRegError() {
        return cidadeRegError;
    }

    public LiveData<String> getEstadoRegError() {
        return estadoRegError;
    }

    public LiveData<String> getNumeroRegError() {
        return numeroRegError;
    }

    public LiveData<Endereco> getEnderecoViaCep() {
        return enderecoViaCep;
    }

    // Getters para Recuperação de Senha e OTP
    public LiveData<String> getEmailEsqueceuError() {
        return emailEsqueceuError;
    }

    public LiveData<Boolean> getEnvioEmailSucesso() {
        return envioEmailSucesso;
    }

    public LiveData<String> getOtpError() {
        return otpError;
    }

    public LiveData<Boolean> getOtpSucesso() {
        return otpSucesso;
    }

    // Getter para mensagens em formato de Toast
    public LiveData<String> getMensagemToast() {
        return mensagemToast;
    }

    // ============================================================================================
    // 3. MÉTODOS DE NEGÓCIO E VALIDAÇÕES
    // ============================================================================================

    /**
     * Consulta o CEP informado através do ConsultarCepUseCase.
     */
    public void consultarCep(String cep) {
        consultarCepUseCase.executar(cep, new EnderecoRepository.ConsultaCepCallback() {
            @Override
            public void onSucesso(Endereco endereco) {
                enderecoViaCep.setValue(endereco);
            }

            @Override
            public void onErro(String mensagemErro) {
                cepRegError.setValue(mensagemErro);
            }
        });
    }

    /**
     * Valida os campos do formulário de login tradicional e realiza a persistência local se solicitado.
     */
    public void realizarLogin(String email, String senha, boolean lembrarCredenciais, SharedPreferences preferences) {
        boolean valido = true;

        if (TextUtils.isEmpty(email)) {
            emailLoginError.setValue("O e-mail não pode estar vazio!");
            valido = false;
        }

        if (TextUtils.isEmpty(senha)) {
            senhaLoginError.setValue("A senha não pode estar vazia!");
            valido = false;
        }

        if (!valido) return;

        UsuarioDto loginDto = new UsuarioDto();
        loginDto.setEmail(email);
        loginDto.setSenha(senha);

        loginSucesso.setValue(true);
        ApiClient.getApiService().realizarLoginApi(loginDto)
                .enqueue(new retrofit2.Callback<UsuarioDto>() {
                    @Override
                    public void onResponse(retrofit2.Call<UsuarioDto> call, retrofit2.Response<UsuarioDto> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            UsuarioDto usuarioDto = response.body();
                            usuarioLogado.setValue(usuarioDto);
                            if (lembrarCredenciais && preferences != null) {
                                SharedPreferences.Editor dados = preferences.edit();
                                dados.putString("email", email);
                                dados.putString("senha", senha);
                                dados.putBoolean("lembrar", true);
                                dados.apply();
                            } else if (preferences != null) {
                                SharedPreferences.Editor dados = preferences.edit();
                                dados.clear();
                                dados.apply();
                            }
                            mensagemToast.setValue("Login realizado com sucesso!");
                            loginSucesso.setValue(true);
                        } else {
                            mensagemToast.setValue("E-mail ou senha inválidos!");
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<UsuarioDto> call, Throwable t) {
                        mensagemToast.setValue("Falha de conexão com o servidor: " + t.getMessage());
                    }
                });
    }

    /**
     * Processa o token de autenticação recebido do SDK do Google Sign-In.
     */
    public void autenticarComGoogle(String idToken) {
        if (TextUtils.isEmpty(idToken)) {
            mensagemToast.setValue("Falha ao obter credenciais do Google.");
            return;
        }

        mensagemToast.setValue("Autenticado com sucesso via Google!");
        loginSucesso.setValue(true);
    }

    /**
     * Valida dados para a criação manual de conta de usuário (sem dados de endereço).
     */
    public void executarCadastro(String nome, String telefone, String email, String senha, String confirmarSenha) {
        executarCadastro(nome, telefone, email, senha, confirmarSenha,
                "", "", "", "", "", "", "", "", null);
    }

    /**
     * Valida em cascata todos os dados exigidos para a criação manual de conta de usuário, incluindo endereço.
     */
    public void executarCadastro(String nome, String telefone, String email, String senha, String confirmarSenha,
                                 String cep, String logradouro, String bairro, String cidade, String estado,
                                 String numero, String complemento, String apelido, SharedPreferences sharedPreferences) {

        // 1. Validação de Nome
        if (TextUtils.isEmpty(nome)) {
            nomeRegError.setValue("O nome é obrigatório");
            return;
        }

        // 2. Validação de Telefone Vazio
        if (TextUtils.isEmpty(telefone)) {
            telefoneRegError.setValue("O telefone é obrigatório");
            return;
        }

        // Sanitização: Remove caracteres não numéricos
        String numerosTelefone = telefone.replaceAll("[^\\d]", "");

        // 3. Validação de Tamanho do Telefone (DDD + Número)
        if (numerosTelefone.length() < 10) {
            telefoneRegError.setValue("Insira um telefone válido com o DDD completo");
            return;
        }

        // 4. Validação de E-mail Vazio
        if (TextUtils.isEmpty(email)) {
            emailRegError.setValue("O e-mail é obrigatório");
            return;
        }

        // 5. Validação do Formato do E-mail
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailRegError.setValue("Insira um e-mail válido");
            return;
        }

        // 6. Validação de Senha Vazia
        if (TextUtils.isEmpty(senha)) {
            senhaRegError.setValue("A senha é obrigatória");
            return;
        }

        // 7. Validação de Tamanho Mínimo da Senha
        if (senha.length() < 8) {
            senhaRegError.setValue("A senha deve ter pelo menos 8 caracteres");
            return;
        }

        // 8. Validação de Campo Confirmar Senha Vazio
        if (TextUtils.isEmpty(confirmarSenha)) {
            confirmarSenhaRegError.setValue("Confirme sua senha");
            return;
        }

        // 9. Validação de Igualdade das Senhas
        if (!senha.equals(confirmarSenha)) {
            confirmarSenhaRegError.setValue("As senhas não estão iguais");
            return;
        }

        // 10. Validações de Endereço (somente se CEP for informado)
        if (!TextUtils.isEmpty(cep) || !TextUtils.isEmpty(logradouro)) {
            if (TextUtils.isEmpty(cep)) {
                cepRegError.setValue("O CEP é obrigatório");
                return;
            }

            if (TextUtils.isEmpty(logradouro)) {
                logradouroRegError.setValue("O logradouro é obrigatório");
                return;
            }

            if (TextUtils.isEmpty(bairro)) {
                bairroRegError.setValue("O bairro é obrigatório");
                return;
            }

            if (TextUtils.isEmpty(cidade)) {
                cidadeRegError.setValue("A cidade é obrigatória");
                return;
            }

            if (TextUtils.isEmpty(estado)) {
                estadoRegError.setValue("O estado é obrigatório");
                return;
            }

            if (TextUtils.isEmpty(numero)) {
                numeroRegError.setValue("O número é obrigatório");
                return;
            }
        }

        // Persistência local do endereço
        if (sharedPreferences != null && !TextUtils.isEmpty(cep)) {
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("cep", cep);
            editor.putString("logradouro", logradouro);
            editor.putString("bairro", bairro);
            editor.putString("cidade", cidade);
            editor.putString("estado", estado);
            editor.putString("numero", numero);
            editor.putString("complemento", complemento);
            editor.putString("apelido", apelido);
            editor.apply();
        }

        // --- INTEGRAÇÃO COM O BACKEND SPRING BOOT ---
        UsuarioDto novoUsuario = new UsuarioDto(nome, email, senha, numerosTelefone, "mock_firebase_uid");

        ApiClient.getApiService().cadastrarUsuario(novoUsuario)
                .enqueue(new retrofit2.Callback<UsuarioDto>() {
                    @Override
                    public void onResponse(retrofit2.Call<UsuarioDto> call, retrofit2.Response<UsuarioDto> response) {
                        if (response.isSuccessful()) {
                            mensagemToast.setValue("Conta criada com sucesso no servidor!");
                            cadastroSucesso.setValue(true);
                        } else {
                            String erroServidor = "Erro desconhecido";
                            try {
                                if (response.errorBody() != null) {
                                    erroServidor = response.errorBody().string();
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            mensagemToast.setValue("Erro do Servidor (" + response.code() + "): " + erroServidor);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<UsuarioDto> call, Throwable t) {
                        mensagemToast.setValue("Falha de conexão com o servidor: " + t.getMessage());
                    }
                });
    }

    /**
     * Valida o e-mail digitado para iniciar o fluxo de recuperação de senha.
     */
    public void enviarEmailRecuperacao(String email) {
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEsqueceuError.setValue("Digite um e-mail válido para envio");
            return;
        }

        mensagemToast.setValue("Código enviado para o e-mail!");
        envioEmailSucesso.setValue(true);
    }

    /**
     * Valida o código OTP digitado pelo usuário.
     */
    public void validarOtp(String codigo) {
        if (TextUtils.isEmpty(codigo) || codigo.length() < 4) {
            otpError.setValue("Digite um código válido");
            return;
        }

        mensagemToast.setValue("Código validado com sucesso!");
        otpSucesso.setValue(true);
    }
}
