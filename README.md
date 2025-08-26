# TVX Movimentação Business

## 1. Introdução

Este projeto é responsável pelo gerenciamento das movimentações financeiras no ecossistema Travelex. A aplicação fornece APIs para criação, consulta e processamento de movimentações, integrando-se com sistemas internos e externos para garantir a consistência e rastreabilidade das operações financeiras.

## 2. Tecnologias Utilizadas

A aplicação utiliza as seguintes tecnologias principais:

- **Java 21**.
- **Spring Boot**.
- **Swagger (OpenApi v3)**: Ferramenta para documentação e teste das APIs.
- **OpenTelemetry**: Para monitoramento e rastreamento distribuído.
- **Jaeger UI**: Interface gráfica que possibilita o acompanhamento dos logs gerados através do Open Telemetry. É possível acessar através da URL: http://localhost:16686/ 
- **Docker**: Utilizado para subir recursos localmente (Postgres, Localstack, OpenTelemetry e Jaeger).

## 3. Configuração e Uso

### 3.1 Pré-requisitos

- JDK 21
- Maven 3.8+
- Docker

### 3.2. Utilizando o Docker para Desenvolvimento Local
1. Localizado em `local/` as configurações estão no arquivo `docker-compose.yaml`. É possível alterar a 
criação do banco de dados (configurar qual porta utilizar, nome do banco, e usuário/senha), recursos utilizados pelo Localstack, configuração do Open Telemetry 
2. Verifique as configurações necessárias (Configurações referentes a AWS com Localstack estão no arquivo `local/setup-localstack.sh`)
   1. A aplicação utiliza Secrets e SQS, porém também pode ser configurado para criação de mais recursos, como filas DLQ, S3, etc...
   2. Verifique os Secrets configurados, e se a referência dele está correta no `application.properties`
   3. Verifique conexões e portas utilizadas para evitar conflitos
3. Crie um arquivo `.env` na raiz do projeto ou defina as seguintes variáveis de ambiente antes de executar o `setup-localstack.sh`:
   ```bash
   LOCALSTACK_ENDPOINT_URL=http://localhost:4566
   LOCALSTACK_APP_SECRET_NAME=tvx-movimentacao-business-local
   LOCALSTACK_TEMPLATE_FIFO_QUEUE_NAME=tvx-movimentacao-business-local.fifo
   LOCALSTACK_REGION=us-east-1

   OAUTH_CLIENT_REGISTRATION_ID=<id>
   OAUTH_CLIENT_PRINCIPAL_NAME=<principal>
   OAUTH_CLIENT_ID=<client-id>
   OAUTH_CLIENT_SECRET=<client-secret>
   OAUTH_CLIENT_AUTHORIZATION_GRANT_TYPE=client_credentials
   OAUTH_CLIENT_TOKEN_URI=<token-uri>

   OTEL_EXPORTER_OTLP_ENDPOINT=<otel-endpoint>
   OTEL_EXPORTER_OTLP_HEADERS_AUTHORIZATION=<authorization-header>
   OTEL_RESOURCE_ATTRIBUTES_SERVICE_VERSION=<service-version>
   OTEL_RESOURCE_ATTRIBUTES_DEPLOYMENT_ENVIRONMENT=<environment>
   ```
### 3.3. Como Executar a Aplicação

1. Clone o repositório
2. Execute os recursos locais com Docker:
   ```bash
   cd local
   docker-compose up -d
   ```
3. Execute a aplicação:

   ```bash
   $env:AWS_REGION="us-east-1"
   mvn spring-boot:run -D"spring-boot.run.profiles"=local
   ```
4. Acesse a documentação da API em: http://localhost:8080/tvx-movimentacao-business/swagger-ui.html

## 4. Configurações Adicionais

Algumas configurações são opcionais e devem ser avaliadas cuidadosamente para cada projeto:

### 4.1 Validação do Cognito

1. Se o seu projeto não requer validação de token via Cognito, remova o pacote:
   `br/com/confidencecambio/tvxmovimentacaobusiness/commons/cognito`
2. Remova as dependências relacionadas ao Cognito no arquivo `pom.xml`.
3. Atualize as configurações no `application.properties` para remover qualquer referência ao Cognito.

#### 4.1.2 Configuração de Atributos Personalizados

Se o seu projeto requer a obtenção de atributos personalizados através do Token, siga estas etapas:

1. Localize o enum `EClaimsSet`
2. Crie o atributo desejado:
    ```java
    NEW_CUSTOM_ATTRIBUTE("document", "custom:doument"); 

3. Modifique o método `extractCustomClaim` na classe `TokenService` para recuperar o novo atributo criado
    ```java 
       public String extractCustomClaim(final JWTClaimsSet claimsSet) throws TokenException {
        return Optional.ofNullable(claimsSet.getClaim(EClaimSet.NEW_CUSTOM_ATTRIBUTE.getClaimKey()))
                .map(Object::toString)
                .orElseThrow(() ->
                        new InvalidTokenException(
                                EAuthenticationError.INVALID_TOKEN.getMessage(),
                                new Exception("Custom claim is missing.")
                        )
                );
    }
4. Na classe `JWTFilter` também é necessário alterar os métodos que configuram o uso do atributo personalizado.
### 4.2 Dependências

Remova dependências não utilizadas no seu projeto. Por exemplo, escolha entre SQS e Kafka conforme a necessidade.
No `pom.xml` há uma aba de dependências opcionais.

## 5. Contribuição

Contribuições são bem-vindas! Por favor, siga estas etapas:

1. Crie uma branch para sua feature (`git checkout -b feature/AmazingFeature`)
2. Commit suas mudanças (`git commit -m 'feat: Add some AmazingFeature'`)
3. Push para a branch (`git push origin feature/AmazingFeature`)
4. Abra um Pull Request para a develop
   1. O PR deve ter pelo menos 2 aprovações de outros desenvolvedores;
   2. Todas as conversas devem ser resolvidas.
5. Faça o merge.


# Mapeamentos para Cibersegurança
## * Valores devem ser ajustados antes de subir em produção.

## URL(s) Externa(s)

* [URL Pública PROD]()
* [URL Pública HML]()
* [URL Pública TST]()
* [URL Pública DES]()

## Esteira

* [Link]()

## Itens (sim, não, à verificar)

| SureCloud?        | CloudFront?       | WAF?              | WAF Atualizado?   | Security Headers? | Snyk na Esteira?  |
| :---------------: | :---------------: | :---------------: | :---------------: | :---------------: | :---------------: |
|                   |                   |                   |                   |                   |                   |

# Guia Rápido do Snyk

## O que é o Snyk?

Snyk é uma ferramenta de segurança focada em desenvolvedores para identificar e corrigir vulnerabilidades em dependências, contêineres, infraestrutura como código e código-fonte.

Ele integra-se facilmente a IDEs, sistemas CI/CD e repositórios, facilitando a manutenção da segurança do seu projeto.

---

## Como funciona?

1. Analisa as dependências e configurações do seu projeto.
2. Consulta uma base atualizada de vulnerabilidades.
3. Apresenta alertas e sugestões de correção.
4. Pode aplicar correções automáticas e monitorar continuamente.

---

## Instalação via CLI

### Requisitos

- Node.js instalado (versão LTS recomendada)
- Conta no [Snyk](https://snyk.io)

### Passos

```bash
npm install -g snyk
snyk auth
snyk test
```

---

## Guia de Instalação do Snyk nas IDEs

### VS Code

1. Abra o VS Code.
2. Pressione `Ctrl+Shift+X` para abrir o painel de extensões.
3. No campo de busca, digite: **Snyk Vulnerability Scanner**.
4. Clique em **Instalar** na extensão do Snyk.
5. Após a instalação, abra o painel lateral do Snyk (ícone do Snyk).
6. Faça login com sua conta do [Snyk](https://snyk.io).
7. Com o plugin ativo, o Snyk vai escanear automaticamente seu projeto e mostrar vulnerabilidades.

### JetBrains (IntelliJ, WebStorm, PyCharm)

1. Abra sua IDE JetBrains.
2. Vá em `File` > `Settings` (ou `Preferences` no macOS).
3. No menu lateral, selecione `Plugins`.
4. Na aba de busca, digite **Snyk**.
5. Clique em **Install** para instalar o plugin oficial do Snyk.
6. Reinicie a IDE para ativar o plugin.
7. Após reiniciar, vá em `Tools` > `Snyk` > `Login`.
8. Faça login com sua conta do [Snyk](https://snyk.io).
9. O plugin passará a mostrar vulnerabilidades direto no seu código, ajudando a corrigir rapidamente.

---

## Dicas adicionais

- Mantenha seu plugin sempre atualizado para garantir que você tenha as últimas definições de vulnerabilidades.
- Explore as configurações do plugin para ajustar alertas e notificações conforme sua necessidade.
- Combine o uso da IDE com o CLI do Snyk para integração em pipelines de CI/CD.
