
# Aurora Mobile

![Java](https://img.shields.io/badge/Java-17-orange)
![Android](https://img.shields.io/badge/Android-Nativo-3DDC84)
![Gradle](https://img.shields.io/badge/Gradle-Build-02303A)
![Retrofit](https://img.shields.io/badge/Retrofit-3.0.0-green)
![Status](https://img.shields.io/badge/Status-Em%20desenvolvimento-yellow)

## Sobre o projeto

O Aurora Mobile é a aplicação Android nativa do ecossistema Aurora, desenvolvido como Trabalho de Conclusão de Curso (TCC), com foco em segurança pessoal, prevenção de situações de risco e comunicação em emergências.

A aplicação possui uma infraestrutura de backend própria, independente da API desenvolvida em NestJS para o Aurora Web.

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

## Tecnologias utilizadas

| Tecnologia | Finalidade |
| --- | --- |
| Java | Linguagem principal da aplicação. |
| Android SDK | Desenvolvimento Android nativo. |
| XML | Construção das interfaces. |
| Gradle | Automação de build e gerenciamento de dependências. |
| Kotlin DSL | Configuração dos arquivos Gradle. |
| Android Jetpack | Componentes e recursos da plataforma Android. |
| Material Design | Padronização dos componentes visuais. |
| View Binding | Acesso aos componentes das interfaces XML. |
| Jetpack Navigation | Navegação entre telas e fragments. |
| Retrofit | Comunicação HTTP com o backend. |
| Gson | Serialização e desserialização de dados JSON. |
| Room | Persistência local baseada em SQLite. |
| OSMDroid | Renderização de mapas do OpenStreetMap. |
| Google Play Services Location | Serviços de geolocalização. |
| Google Play Services Auth | Suporte à autenticação Google. |
| Glide | Carregamento e gerenciamento de imagens. |
| Firebase Analytics | Suporte à coleta de métricas de utilização. |
| JUnit | Testes unitários. |
| Espresso | Testes instrumentados de interface. |

## Arquitetura da aplicação

A aplicação possui uma organização baseada na separação de responsabilidades, distribuindo componentes de interface, gerenciamento de estado, comunicação HTTP e persistência local.

### Principais componentes

- **Activities:** gerenciamento das telas e fluxos da aplicação.
- **Fragments:** componentes reutilizáveis de interface.
- **ViewModels:** gerenciamento de estado e dados da interface.
- **Adapters:** apresentação de coleções de dados.
- **API Client:** configuração da comunicação HTTP.
- **API Service:** definição das operações disponibilizadas pelo backend.
- **Resources:** layouts, imagens, estilos e demais recursos visuais.

### Arquitetura atual

```mermaid
flowchart TD
    A[Aurora Mobile - Java] --> B[Retrofit]
    B --> C[Backend Mobile]
    A --> D[Room / SQLite]
    A --> E[Google Play Services]
    A --> F[OSMDroid / OpenStreetMap]

    G[Aurora Web - React] --> H[Backend NestJS]
    H --> I[(MySQL)]
```

Atualmente, as aplicações Web e Mobile possuem backends independentes, permitindo que os responsaveis  desenvolva suas funcionalidades de acordo com as necessidades específicas de sua plataforma.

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

### Organização dos diretórios

| Caminho | Responsabilidade |
| --- | --- |
| `app/src/main/java/` | Código-fonte da aplicação Android. |
| `rede/api/` | Comunicação com o backend e definição dos serviços HTTP. |
| `ui/` | Componentes de interface e funcionalidades. |
| `app/src/main/res/` | Layouts XML, imagens, estilos e recursos visuais. |
| `AndroidManifest.xml` | Declaração de componentes e permissões Android. |
| `gradle/libs.versions.toml` | Catálogo centralizado de dependências. |
| `app/build.gradle.kts` | Configuração do módulo da aplicação. |

## Requisitos do ambiente

- Android Studio.
- JDK compatível com a configuração do projeto.
- Android SDK.
- Emulador ou dispositivo físico Android.
- Acesso ao backend da aplicação Mobile.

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

Abra o projeto no Android Studio e aguarde a sincronização das dependências do Gradle.

Verifique as configurações dos serviços externos e o endereço do backend utilizado pela aplicação.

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

## Ecossistema Aurora

O Aurora é composto por diferentes repositórios, cada um responsável por uma parte do sistema.

| Repositório | Responsabilidade | Tecnologias |
| --- | --- | --- |
| [Aurora Backend](https://github.com/Xavees/Aurora) | API destinada à centralização das regras de negócio e dos recursos do ecossistema. | NestJS, TypeScript, TypeORM e MySQL |
| [Aurora Web](https://github.com/Xavees/AuroraWeb) | Interface web do ecossistema Aurora. | React, TypeScript e Vite |
| [Aurora Embarcado](https://github.com/isaias-rocha/TCC_Dispositivo_Embarcado) | Dispositivo embarcado voltado à segurança pessoal. | Sistemas embarcados |
| [Aurora TCC](https://github.com/isaias-rocha/TCC) | Repositório geral do Trabalho de Conclusão de Curso. | Documentação e recursos do projeto |

## Evolução futura — Aurora Mobile Multiplataforma

Como parte da evolução tecnológica do projeto Aurora, está previsto o desenvolvimento de uma nova aplicação mobile utilizando React Native e TypeScript.

A nova aplicação será desenvolvida com uma abordagem multiplataforma, possibilitando a disponibilização do Aurora tanto para Android quanto para iOS, reduzindo a necessidade de manter implementações independentes para cada sistema operacional.

Diferentemente da versão Android nativa atual, a futura aplicação será integrada diretamente ao backend desenvolvido em NestJS, compartilhando a mesma infraestrutura utilizada pelo Aurora Web.

### Tecnologias previstas

- React Native.
- TypeScript.
- API REST.
- NestJS.
- TypeORM.
- MySQL.

### Objetivos da evolução

- Disponibilizar a aplicação para Android e iOS.
- Centralizar as regras de negócio em um único backend.
- Compartilhar dados entre as plataformas Web e Mobile.
- Reduzir a duplicação de regras de negócio.
- Padronizar os contratos de comunicação com a API.
- Facilitar a manutenção e evolução do ecossistema.
- Reaproveitar conhecimentos e contratos TypeScript entre aplicações.

### Arquitetura futura

```mermaid
flowchart TD
    A[Aurora Web - React]
    B[Aurora Mobile - React Native]
    C[Android]
    D[iOS]
    E[Backend Central - NestJS]
    F[(MySQL)]
    G[Dispositivo Embarcado]

    C --> B
    D --> B
    A --> E
    B --> E
    E --> F
    G -. Integracao prevista .-> B
```

A centralização do backend permitirá que diferentes clientes consumam os mesmos serviços, mantendo consistência nas regras de negócio, autenticação, autorização e persistência dos dados.

A versão Android nativa representa a implementação original do Aurora Mobile, enquanto a futura versão multiplataforma representa uma nova etapa de evolução arquitetural do projeto.

## Equipe de desenvolvimento

- Isaias Rocha de Jesus
- Luís Fernando Almeida de Oliveira
- Matheus Trindade do Nascimento
- Gilson Reis Soares

## Status do projeto

| Componente | Status |
| --- | --- |
| Mobile Android nativo | Em desenvolvimento |
| Backend Mobile independente | Arquitetura atual |
| Backend NestJS | Em desenvolvimento |
| Aplicação Web | Em desenvolvimento |
| Dispositivo embarcado | Em desenvolvimento |
| Mobile React Native | Planejamento futuro |
| Integração centralizada Web e Mobile | Planejamento futuro |

---

**Aurora — Tecnologia a serviço da segurança pessoal.**
