# Modelagem de Dados – tvx-movimentacao-business

## 1. Visão Geral da Arquitetura de Dados

**Importante:** A arquitetura de dados deste sistema funciona como um **espelho de informações**, consolidando dados de diferentes domínios para fins de movimentação e consulta. **Não é o sistema de origem (source of truth)** para o cadastro de clientes ou para a criação de contratos.

Os objetivos principais são:
*   **Armazenar Informações de Clientes:** Manter uma cópia local para acesso rápido e atualização de saldo.
*   **Gerenciar Movimentações (Transações):** Registrar todas as operações financeiras (PIX, Câmbio, etc.).
*   **Processar Eventos Externos:** Consolidar callbacks e notificações recebidas via webhooks de parceiros.

Esta documentação é um documento vivo e deve ser atualizada para refletir quaisquer mudanças na modelagem de dados.

## 2. Contexto na Arquitetura

O `tvx-movimentacao-business` é um serviço central para a persistência de transações, mas atua como um consumidor de eventos gerados por outros serviços no ecossistema. As principais fontes de dados são:

*   **PIX (via Matera):** O serviço `tvx-core-banking-notification-dispatcher-business` recebe webhooks do Matera, processa-os e envia os dados de `CASH-IN` para este serviço.
*   **TED (via Webservice JD):** O serviço `tvx-lambda-ted-processing` consome dados de TED (originados de um Webservice JD) de uma fila SQS e envia as informações de `CASH-IN` para este serviço.
*   **Operações Internas (CASH-OUT):** Requisições de débito são iniciadas por outros serviços, como o `change-integration`, que validam a operação e disparam o fluxo de `CASH-OUT`.

## 3. Diagramas de Fluxo e Acesso

### 3.1. Fluxo de Entrada (CASH-IN)

O diagrama a seguir detalha o fluxo de transações de entrada (CASH-IN), desde a origem até a persistência.

```mermaid
graph TD
    subgraph "Fluxo de Entrada (CASH-IN)"
        direction LR
        A["Origem PIX (Dispatcher)<br/>Origem TED (SQS)"] --> B("API do tvx-movimentacao-business");
        B --> C["WebhookRawEvent<br/>(rawJson, receivedAt)"];
        B --> D["ExternalEvents<br/>(status, callbackType)"];
        B --> E{"Transação Atômica"};
        E --> F["Transaction<br/>(type='CASH_IN', status)"];
        E --> G["ManagementAccountClients<br/>(balance)"];
    end

    style C fill:#f9f,stroke:#333,stroke-width:2px
    style D fill:#f9f,stroke:#333,stroke-width:2px
    style F fill:#f9f,stroke:#333,stroke-width:2px
    style G fill:#f9f,stroke:#333,stroke-width:2px
```

### 3.2. Fluxo de Saída (CASH-OUT)

O diagrama a seguir detalha o fluxo de transações de saída (CASH-OUT), iniciado por requisições internas.

```mermaid
graph TD
    subgraph "Fluxo de Saída (CASH-OUT)"
        direction LR
        H["Requisição Interna<br/>(ex: change-integration)"] --> I("API do tvx-movimentacao-business");
        I --> J{"Transação Atômica"};
        J --> K["Transaction<br/>(type='CASH_OUT', status)"];
        J --> L["ManagementAccountClients<br/>(balance)"];
    end

    style K fill:#f9f,stroke:#333,stroke-width:2px
    style L fill:#f9f,stroke:#333,stroke-width:2px
```

### Padrão de Acesso: Consulta de Extrato por Conta

O diagrama de sequência demonstra a busca de transações de um cliente para a montagem de um extrato, com a utilização de um Índice Secundário Global (GSI).

```mermaid
sequenceDiagram
    participant Client as Cliente (App)
    participant Service as tvx-movimentacao-business
    participant DynamoDB

    Client->>Service: GET /extrato?conta=12345&de=2023-10-01&ate=2023-10-31
    Service->>DynamoDB: Query(GSI: accountId-timestamp-index)<br/>PK="12345"<br/>SK between "2023-10-01" and "2023-10-31"
    DynamoDB-->>Service: Retorna itens da tabela 'Transaction'
    Service-->>Client: Resposta JSON com a lista de transações
```

## 4. Estrutura de Dados DynamoDB – Conta Gerencial

(As tabelas de estrutura de dados permanecem as mesmas da versão anterior)

### Tabela: `ManagementAccountClients`

| Campo | Valor |
| --- | --- |
| **Nome lógico** | `ManagementAccountClientsTable` |
| **Nome físico (prop)** | `dynamodb.tables.managementAccountClients` |
| **PK** | `documentId` |
| **SK** | — |
| **Streams** | Opcional (recomendado para auditoria) |
| **Criptografia** | KMS gerenciado |

**Atributos**
| Atributo | Tipo | Obrigatório | Observações |
| --- | --- | --- | --- |
| `documentId` | S | Sim (PK) | UUID gerado se ausente |
| `clientName` | S | Não | |
| `status` | S | Não | `ACTIVE`/`INACTIVE` |
| `clientType` | S | Não | `PF`/`PJ` |
| `email` | S | Não | |
| `phone` | S | Não | |
| `balance` | N | Não | Atualizado via `TransactWriteItems` |
| `createdAt` | S (ISO-8601) | Não | |
| `updatedAt` | S (ISO-8601) | Não | |

**Índices (GSI):** Nenhum GSI definido para esta tabela no código atual.
**Padrões de acesso:** Leitura por PK (`documentId`) para verificar existência e saldo; update atômico do saldo junto com `Transaction`.

---

### Tabela: `Transaction`

| Campo | Valor |
| --- | --- |
| **Nome lógico** | `TransactionTable` |
| **Nome físico (prop)** | `dynamodb.tables.transaction` |
| **PK** | `documentId` |
| **SK** | — |
| **Streams** | Recomendado (`NEW_AND_OLD_IMAGES`) |
| **Criptografia** | KMS gerenciado |

**Atributos**
| Atributo | Tipo | Obrigatório | Observações |
| --- | --- | --- | --- |
| `documentId` | S | Sim (PK) | Gerado se ausente |
| `transactionId` | S | Não | Id de negócio |
| `status` | S | Não | `APPROVED`/`REJECTED`/etc. |
| `type` | S | Não | `CASH_IN`/`CASH_OUT`/etc. |
| `original_amount` | N | Não | |
| `received_amount` | N | Não | |
| `final_balance` | N | Não | Saldo após operação |
| `description` | S | Não | |
| `correlationId` | S | Não | |
| `fxContractId` | S | Não | Usado em GSI |
| `externalIdentifier` | S | Não | Usado em GSI |
| `creditOriginDetails`| M | Não | `Map<String,String>` |
| `timestamp` | S (ISO-8601) | Não | SortKey nos GSIs |
| `accountId` | S | Não | Usado em GSI |

**Índices (GSI)**
| Nome do GSI | PK | SK | Projection | Ordenação | Padrão de acesso (query) | Notas |
| --- | --- | --- | --- | --- | --- | --- |
| `accountId-timestamp-index` | `accountId` | `timestamp` | `ALL` | ASC/DESC | Extrato por conta: `Query(accountId=:accId)` | Evitar hot partition em contas com tráfego extremo |
| `externalIdentifier-timestamp-index`| `externalIdentifier` | `timestamp` | `ALL` | ASC/DESC | Auditoria por ID externo: `Query(externalIdentifier=:extId)` | IDs muito reutilizados podem criar hot partitions |
| `fxContractId-timestamp-index` | `fxContractId` | `timestamp` | `ALL` | ASC/DESC | Conciliação por contrato: `Query(fxContractId=:fxId)` | — |

---

### Tabela: `ExternalEvents`

| Campo | Valor |
| --- | --- |
| **Nome lógico** | `ExternalEventsTable` |
| **Nome físico (prop)** | `dynamodb.tables.externalEvents` |
| **PK** | `id` |
| **SK** | — |
| **Streams** | Não Habilitado |
| **Criptografia** | KMS gerenciado |

**Atributos**
| Atributo | Tipo | Obrigatório | Observações |
| --- | --- | --- | --- |
| `id` | S | Sim (PK) | `transactionId` quando presente; senão `txn-<uuid>` |
| `transactionId` | S | Não | |
| `original_amount` | N | Não | |
| `received_amount` | N | Não | |
| `externalIdentifier`| S | Não | Usado em GSI |
| `recipientAccount` | S (JSON) | Não | Objeto serializado |
| `financialStatement`| S (JSON) | Não | Mapa serializado |
| `status` | S | Não | |
| `callbackType` | S | Não | |
| `instantPayment` | S (JSON) | Não | Payload serializado |
| `mediator` | S | Não | Ex: Matera, JD |
| `version` | S | Não | |
| `timestamp` | S (ISO-8601) | Não | SortKey no GSI |

**Índices (GSI)**
| Nome do GSI | PK | SK | Projection | Ordenação | Padrão de acesso (query) | Notas |
| --- | --- | --- | --- | --- | --- | --- |
| `externalIdentifier-timestamp-index` | `externalIdentifier` | `timestamp` | `ALL` | ASC/DESC | Auditoria/consulta temporal por ID externo | Garantir boa cardinalidade de `externalIdentifier` |

---

### Tabela: `WebhookRawEvent`

| Campo | Valor |
| --- | --- |
| **Nome lógico** | `WebhookRawEventTable` |
| **Nome físico (prop)** | `dynamodb.tables.webhook_raw_event` |
| **PK** | `id` |
| **SK** | — |
| **Streams** | Não Habilitado |
| **Criptografia** | KMS gerenciado |

**Atributos**
| Atributo | Tipo | Obrigatório | Observações |
| --- | --- | --- | --- |
| `id` | S | Sim (PK) | UUID |
| `transactionId` | S | Não | |
| `callbackType` | S | Não | |
| `rawJson` | S | Não | Payload do webhook |
| `receivedAt` | S (ISO-8601) | Não | Momento da recepção |

**Índices (GSI):** Nenhum GSI definido no código atual para esta tabela.

## 5. Diagrama de Entidade-Relacionamento (Visão Lógica)

O diagrama foca nos relacionamentos lógicos entre as entidades de dados, destacando as chaves principais.

```mermaid
erDiagram
    ManagementAccountClients {
        String documentId "PK"
        String clientName
        BigDecimal balance
    }

    Transaction {
        String documentId "PK, FK"
        Instant timestamp "SK (para GSIs)"
        String transactionId
        String accountId "GSI"
        String externalIdentifier "GSI"
    }

    ExternalEvents {
        String id "PK"
        String transactionId "FK"
        String externalIdentifier "GSI"
    }

    WebhookRawEvent {
        String id "PK"
        String transactionId "FK"
    }

    ManagementAccountClients ||--|{ Transaction : "possui"
    Transaction ||--o{ ExternalEvents : "desencadeia"
    Transaction ||--o{ WebhookRawEvent : "gera"
```

## 6. Ativação de DynamoDB Streams

*   **Tabela `Transaction`:** O Stream é **habilitado** (`NEW_AND_OLD_IMAGES`) e utilizado para processar eventos de **débito (CASH-OUT)**, conforme ilustrado no diagrama de arquitetura pelo consumidor `tvx-lambda-bolsao-event-processing`.
*   **Tabela `ExternalEvents`:** Streams **não são necessários** no momento, pois não há consumidores para estes eventos definidos na arquitetura.

## 7. Notas Operacionais

*   **Ordenação:** A ordenação em consultas GSI é controlada por `scanIndexForward` (`true`=ASC, `false`=DESC) sobre a Sort Key `timestamp`.
*   **Capacidade:** Considerar o modo `PAY_PER_REQUEST` (On-Demand) para perfis de carga variáveis. Ajustar para `Provisioned` com Auto Scaling se o tráfego se estabilizar.
*   **Observabilidade:** Monitorar métricas de consumo de capacidade (WCU/RCU), latência de `TransactWriteItems` e erros. Utilizar `transactionId` e `externalIdentifier` em logs para rastreabilidade.
*   **Backups:** Habilitar Point-in-Time Recovery (PITR) para as tabelas `Transaction` e `ManagementAccountClients`.
*   **Segurança:** Aplicar princípio do menor privilégio em políticas IAM. Utilizar chaves KMS gerenciadas pela AWS. Mascarar dados sensíveis (PII) em logs.

## 8. Diagrama de Entidade-Relacionamento (Visão Física Completa)

Este diagrama apresenta todas as colunas de cada tabela. É detalhado para referência técnica, mas menos legível para uma visão geral dos relacionamentos.

```mermaid
erDiagram
    ManagementAccountClients {
        String documentId "PK"
        String clientName
        String status
        String clientType
        String email
        String phone
        BigDecimal balance
        Instant createdAt
        Instant updatedAt
    }

    Transaction {
        String documentId "PK, FK"
        String transactionId
        String status
        String externalIdentifier "GSI PK"
        String accountId "GSI PK"
        BigDecimal originalAmount
        BigDecimal processedAmount
        BigDecimal finalBalance
        String description
        String fxContractId "GSI PK"
        String correlationId
        String type
        String creditOriginDetails "Map"
        Instant timestamp "GSI SK"
    }

    ExternalEvents {
        String id "PK"
        String transactionId "FK"
        BigDecimal originalAmount
        BigDecimal receivedAmount
        String externalIdentifier "GSI PK"
        String recipientAccount "JSON"
        String financialStatement "JSON"
        String status
        String callbackType
        String instantPayment "JSON"
        String mediator
        String version
        Instant timestamp "GSI SK"
    }

    WebhookRawEvent {
        String id "PK"
        String transactionId "FK"
        String callbackType
        String rawJson
        String receivedAt
    }

    ManagementAccountClients ||--|{ Transaction : "possui"
    Transaction ||--o{ ExternalEvents : "desencadeia"
    Transaction ||--o{ WebhookRawEvent : "gera"
```