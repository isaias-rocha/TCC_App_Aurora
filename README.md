
# Aurora Mobile

![Java](https://img.shields.io/badge/Java-17-orange)
![Android](https://img.shields.io/badge/Android-Nativo-3DDC84)
![Gradle](https://img.shields.io/badge/Gradle-Build-02303A)
![Retrofit](https://img.shields.io/badge/Retrofit-3.0.0-green)
![Room](https://img.shields.io/badge/Room-2.8.5-blue)
![Status](https://img.shields.io/badge/Status-Em%20desenvolvimento-yellow)

## Sobre o projeto

O Aurora Mobile é a aplicação Android do ecossistema Aurora, desenvolvido como Trabalho de Conclusão de Curso (TCC), com foco em segurança pessoal, prevenção de situações de risco e comunicação em emergências.

A aplicação permite que usuários compartilhem sua localização, gerenciem círculos de confiança e utilizem recursos de segurança pessoal, comunicando-se com uma API central responsável pelas regras de negócio e persistência dos dados.

## Funcionalidades

- Cadastro e autenticação de usuários.
- Gerenciamento do perfil.
- Criação e gerenciamento de círculos de confiança.
- Compartilhamento de localização.
- Visualização de membros no mapa.
- Gerenciamento de contatos.
- Envio e recebimento de alertas SOS.
- Mensagens e conversas entre usuários.
- Visualização de áreas de risco.
- Integração com o backend central do Aurora.

## Tecnologias utilizadas

| Tecnologia | Finalidade |
| --- | --- |
| Java 17 | Linguagem principal da aplicação. |
| Android SDK | Desenvolvimento Android nativo. |
| XML | Construção das interfaces. |
| Gradle | Automação de build e gerenciamento de dependências. |
| Kotlin DSL | Configuração dos arquivos Gradle. |
| Android Jetpack | Componentes e recursos da plataforma Android. |
| Material Design | Componentes visuais e padronização da interface. |
| View Binding | Acesso aos componentes das interfaces XML. |
| Jetpack Navigation | Navegação entre telas e fragments. |
| Retrofit 3.0.0 | Comunicação HTTP com a API REST. |
| Gson | Serialização e desserialização de dados JSON. |
| Room 2.8.5 | Persistência local baseada em SQLite. |
| OSMDroid | Renderização de mapas do OpenStreetMap. |
| Google Play Services Location | Serviços de geolocalização. |
| Google Play Services Auth | Suporte à autenticação Google. |
| Glide | Carregamento e gerenciamento de imagens. |
| Firebase Analytics | Suporte à coleta de métricas de utilização. |
| JUnit | Testes unitários. |
| Espresso | Testes instrumentados de interface. |

## Arquitetura da aplicação

A aplicação utiliza uma organização baseada na separação de responsabilidades, distribuindo componentes de interface, gerenciamento de estado, comunicação com serviços externos e persistência de dados.

Entre os principais componentes estão:

- **Activities:** gerenciamento das telas e fluxos da aplicação.
- **Fragments:** componentes reutilizáveis de interface.
- **ViewModels:** gerenciamento de estado e dados da interface.
- **Adapters:** apresentação de coleções de dados em componentes visuais.
- **API Client:** configuração da comunicação HTTP.
- **API Service:** definição das operações disponibilizadas pela API REST.
- **Resources:** layouts, imagens, estilos e demais recursos visuais.

### Comunicação entre componentes

```mermaid
flowchart LR
    A[Interface Android] --> B[ViewModels]
    B --> C[Retrofit / API Service]
    C --> D[Backend NestJS]
    D --> E[(MySQL)]
    A --> F[Servicos de localizacao]
    F --> G[Google Play Services]
    A --> H[OSMDroid]
    H --> I[OpenStreetMap]
```

O backend central concentra as regras de negócio compartilhadas entre as aplicações do ecossistema, enquanto o aplicativo Android é responsável pela experiência mobile e pela utilização dos recursos nativos do dispositivo.

## Estrutura do projeto

```text
TCC_App_Aurora/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/equipe1/aurora/
│   │       │       ├── rede/
│   │       │       │   └── api/
│   │       │       ├── ui/
│   │       │       └── ...
│   │       ├── res/
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── README.md
```

### Principais diretórios e arquivos

| Caminho | Responsabilidade |
| --- | --- |
| `app/src/main/java/` | Código-fonte da aplicação Android. |
| `rede/api/` | Comunicação com o backend e definição dos serviços HTTP. |
| `ui/` | Componentes de interface e funcionalidades organizadas em telas. |
| `app/src/main/res/` | Recursos visuais, layouts XML, imagens e estilos. |
| `AndroidManifest.xml` | Declaração de componentes e permissões Android. |
| `gradle/libs.versions.toml` | Catálogo centralizado de versões e dependências. |
| `app/build.gradle.kts` | Configuração do módulo da aplicação. |

## Requisitos do ambiente

- Android Studio.
- JDK 17 ou ambiente compatível com a versão do Gradle e AGP.
- Android SDK 37.
- Emulador ou dispositivo físico com Android 10 ou superior.
- Conexão com o backend para utilização dos recursos integrados.

### Configurações Android

| Configuração | Valor |
| --- | --- |
| Application ID | `com.equipe1.aurora` |
| Minimum SDK | 29 |
| Target SDK | 37 |
| Compile SDK | 37 |
| Version Name | 1.0 |
| Version Code | 1 |

## Executando o projeto

### 1. Clone o repositório

```bash
git clone https://github.com/isaias-rocha/TCC_App_Aurora.git
```

### 2. Acesse o diretório

```bash
cd TCC_App_Aurora
```

### 3. Configure o ambiente

Abra o projeto utilizando o Android Studio e aguarde a sincronização das dependências do Gradle.

Configure os serviços externos necessários e verifique o endereço da API utilizado pelo aplicativo.

### 4. Execute a aplicação

Selecione um emulador Android ou conecte um dispositivo físico com a depuração USB habilitada.

Execute a aplicação pelo Android Studio.

## Build e testes

### Gerar APK de desenvolvimento

Linux/macOS:

```bash
./gradlew assembleDebug
```

Windows:

```bash
gradlew.bat assembleDebug
```

### Executar testes unitários

```bash
./gradlew test
```

### Executar testes instrumentados

```bash
./gradlew connectedAndroidTest
```

Os testes instrumentados exigem um dispositivo Android ou emulador conectado.

## Ecossistema Aurora

O Aurora é composto por diferentes repositórios, cada um responsável por uma parte do sistema.

| Repositório | Responsabilidade | Tecnologias |
| --- | --- | --- |
| [Aurora Backend](https://github.com/Xavees/Aurora) | API central em construção, futuramente agregando ao Mobile | NestJS, TypeScript, TypeORM e MySQL |
| [Aurora Web](https://github.com/Xavees/AuroraWeb) | Interface web do ecossistema. | React, TypeScript e Vite |
| [Aurora Embarcado](https://github.com/isaias-rocha/TCC_Dispositivo_Embarcado) | Dispositivo embarcado voltado à segurança pessoal. | Sistemas embarcados |
| [Aurora TCC](https://github.com/isaias-rocha/TCC) | Repositório geral do Trabalho de Conclusão de Curso. | Documentação e recursos do projeto |

### Visão geral do ecossistema

```mermaid
flowchart TD
    A[Aurora Mobile - Android] --> B[Aurora Backend - NestJS]
    C[Aurora Web - React] --> B
    D[Aurora Embarcado] -. Integracao .-> A
    B --> E[(MySQL)]
```

A separação dos componentes permite o desenvolvimento, versionamento e manutenção independente das aplicações, mantendo a centralização das regras de negócio no backend.

## Equipe de desenvolvimento

- Isaias Rocha de Jesus
- Luís Fernando Almeida de Oliveira
- Matheus Trindade do Nascimento
- Gilson Reis Soares
- Julio Cesar


## Status do projeto

O projeto encontra-se em desenvolvimento acadêmico, com funcionalidades em implementação, integração e validação.

---

**Aurora — Tecnologia a serviço da segurança pessoal.**
