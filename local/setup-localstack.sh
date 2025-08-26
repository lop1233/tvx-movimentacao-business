#!/usr/bin/env bash

# Load variables from .env when available
if [ -f "$(dirname "$0")/../.env" ]; then
    set -a
    . "$(dirname "$0")/../.env"
    set +a
fi

# Configurações
LOCALSTACK_ENDPOINT_URL="${LOCALSTACK_ENDPOINT_URL:-http://localhost:4566}"
LOCALSTACK_APP_SECRET_NAME="${LOCALSTACK_APP_SECRET_NAME:-tvx-movimentacao-business-local}"
LOCALSTACK_TEMPLATE_FIFO_QUEUE_NAME="${LOCALSTACK_TEMPLATE_FIFO_QUEUE_NAME:-tvx-movimentacao-business-local.fifo}"
LOCALSTACK_REGION="${LOCALSTACK_REGION:-us-east-1}"

# Nomeação dinâmica por stage/sufixo
TABLE_STAGE="${TABLE_STAGE:-local}"
DYNAMODB_TABLES_SUFFIX="${DYNAMODB_TABLES_SUFFIX:--${TABLE_STAGE}}"

# Nomes finais das tabelas esperadas pela aplicação local
DDB_TABLE_MANAGEMENT_ACCOUNT_CLIENTS="${DDB_TABLE_MANAGEMENT_ACCOUNT_CLIENTS:-tvx-management-account-clients${DYNAMODB_TABLES_SUFFIX}}"
DDB_TABLE_TRANSACTION="${DDB_TABLE_TRANSACTION:-tvx-transaction${DYNAMODB_TABLES_SUFFIX}}"
DDB_TABLE_EXTERNAL_EVENTS="${DDB_TABLE_EXTERNAL_EVENTS:-tvx-external-events${DYNAMODB_TABLES_SUFFIX}}"
DDB_TABLE_WEBHOOK_RAW_EVENT="${DDB_TABLE_WEBHOOK_RAW_EVENT:-tvx-webhook-raw-event${DYNAMODB_TABLES_SUFFIX}}"


# Configuração padrão da AWS CLI
aws configure set region "$LOCALSTACK_REGION"
aws configure set output json

#---------------------------------------------------------------------------

# Função para criação de Secret
create_secret() {
    local secret_name="$1"

    echo "Criando secret '$secret_name'..."

    aws secretsmanager create-secret \
        --name "$secret_name" \
        --description "OAuth2 credentials for the application" \
        --secret-string "{
            \"OAUTH_CLIENT_REGISTRATION_ID\": \"${OAUTH_CLIENT_REGISTRATION_ID}\",
            \"OAUTH_CLIENT_PRINCIPAL_NAME\": \"${OAUTH_CLIENT_PRINCIPAL_NAME}\",
            \"OAUTH_CLIENT_ID\": \"${OAUTH_CLIENT_ID}\",
            \"OAUTH_CLIENT_SECRET\": \"${OAUTH_CLIENT_SECRET}\",
            \"OAUTH_CLIENT_AUTHORIZATION_GRANT_TYPE\": \"${OAUTH_CLIENT_AUTHORIZATION_GRANT_TYPE}\",
            \"OAUTH_CLIENT_TOKEN_URI\": \"${OAUTH_CLIENT_TOKEN_URI}\",
            \"OTEL_EXPORTER_OTLP_ENDPOINT\": \"${OTEL_EXPORTER_OTLP_ENDPOINT}\",
            \"OTEL_EXPORTER_OTLP_HEADERS_AUTHORIZATION\": \"${OTEL_EXPORTER_OTLP_HEADERS_AUTHORIZATION}\",
            \"OTEL_RESOURCE_ATTRIBUTES_SERVICE_VERSION\": \"${OTEL_RESOURCE_ATTRIBUTES_SERVICE_VERSION}\",
            \"OTEL_RESOURCE_ATTRIBUTES_DEPLOYMENT_ENVIRONMENT\": \"${OTEL_RESOURCE_ATTRIBUTES_DEPLOYMENT_ENVIRONMENT}\"
        }" \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || echo "Secret já existe ou erro na criação"
}

# Função para criação de fila SQS
create_queue() {
    local queue_name="$1"
    local is_fifo="$2"
    local content_based_deduplication="$3"

    local attributes="{\"RedrivePolicy\":\"{\\\"maxReceiveCount\\\":\\\"10\\\"}\"}"

    if [ "$is_fifo" = "true" ]; then
        attributes="{\"RedrivePolicy\":\"{\\\"maxReceiveCount\\\":\\\"10\\\"}\",\"FifoQueue\":\"true\",\"ContentBasedDeduplication\":\"$content_based_deduplication\"}"
    fi

    aws --endpoint-url="$LOCALSTACK_ENDPOINT_URL" sqs create-queue \
        --queue-name "$queue_name" \
        --attributes "$attributes" || echo "Fila já existe ou erro na criação"

    echo "Queue '$queue_name' criada com sucesso."
}

create_dynamodb_table() {
    local table_name="$1"
    local hash_key="$2"
    local attribute_type="$3"

    echo "Criando tabela DynamoDB '$table_name'..."

    aws dynamodb create-table \
        --table-name "$table_name" \
        --attribute-definitions AttributeName="$hash_key",AttributeType="$attribute_type" \
        --key-schema AttributeName="$hash_key",KeyType=HASH \
        --billing-mode PAY_PER_REQUEST \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || echo "Tabela '$table_name' já existe ou erro na criação"
}

create_external_events_table_with_gsi() {
    local table_name="${DDB_TABLE_EXTERNAL_EVENTS}"

    echo "Deletando tabela '$table_name' (caso exista)..."
    aws dynamodb delete-table \
        --table-name "$table_name" \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" >/dev/null 2>&1 || echo "Tabela não existia."

    aws dynamodb wait table-not-exists \
        --table-name "$table_name" \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || true

    echo "Criando tabela '$table_name' com GSI 'externalIdentifier-timestamp-index'..."

    aws dynamodb create-table \
        --table-name "$table_name" \
        --attribute-definitions \
            AttributeName=id,AttributeType=S \
            AttributeName=transactionId,AttributeType=S \
            AttributeName=externalIdentifier,AttributeType=S \
            AttributeName=timestamp,AttributeType=S \
        --key-schema \
            AttributeName=id,KeyType=HASH \
            AttributeName=transactionId,KeyType=RANGE \
        --billing-mode PAY_PER_REQUEST \
        --global-secondary-indexes '[
            {
                "IndexName": "externalIdentifier-timestamp-index",
                "KeySchema": [
                    { "AttributeName": "externalIdentifier", "KeyType": "HASH" },
                    { "AttributeName": "timestamp", "KeyType": "RANGE" }
                ],
                "Projection": { "ProjectionType": "ALL" }
            }
        ]' \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || echo "Erro na criação da tabela '$table_name'"
}


create_transaction_table_with_both_gsis() {
    local table_name="${DDB_TABLE_TRANSACTION}"

    echo "Deletando tabela '$table_name' (caso exista)..."
    aws dynamodb delete-table \
        --table-name "$table_name" \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" >/dev/null 2>&1 || echo "Tabela não existia."

    aws dynamodb wait table-not-exists \
        --table-name "$table_name" \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || true

    echo "Criando tabela '$table_name' com GSIs 'externalIdentifier-timestamp-index', 'accountId-timestamp-index' e 'fxContractId-timestamp-index'..."

    aws dynamodb create-table \
        --table-name "$table_name" \
        --attribute-definitions \
            AttributeName=documentId,AttributeType=S \
            AttributeName=externalIdentifier,AttributeType=S \
            AttributeName=accountId,AttributeType=S \
            AttributeName=fxContractId,AttributeType=S \
            AttributeName=timestamp,AttributeType=S \
        --key-schema \
            AttributeName=documentId,KeyType=HASH \
            AttributeName=timestamp,KeyType=RANGE \
        --billing-mode PAY_PER_REQUEST \
        --global-secondary-indexes '[
            {
                "IndexName": "externalIdentifier-timestamp-index",
                "KeySchema": [
                    { "AttributeName": "externalIdentifier", "KeyType": "HASH" },
                    { "AttributeName": "timestamp", "KeyType": "RANGE" }
                ],
                "Projection": { "ProjectionType": "ALL" }
            },
            {
                "IndexName": "accountId-timestamp-index",
                "KeySchema": [
                    { "AttributeName": "accountId", "KeyType": "HASH" },
                    { "AttributeName": "timestamp", "KeyType": "RANGE" }
                ],
                "Projection": { "ProjectionType": "ALL" }
            },
            {
                "IndexName": "fxContractId-timestamp-index",
                "KeySchema": [
                    { "AttributeName": "fxContractId", "KeyType": "HASH" },
                    { "AttributeName": "timestamp", "KeyType": "RANGE" }
                ],
                "Projection": { "ProjectionType": "ALL" }
            }
        ]' \
        --endpoint-url "$LOCALSTACK_ENDPOINT_URL" || echo "Erro na criação da tabela '$table_name'"
}


#---------------------------------------------------------------------------

# Execuções
create_secret "$LOCALSTACK_APP_SECRET_NAME"
create_queue "$LOCALSTACK_TEMPLATE_FIFO_QUEUE_NAME" "true" "true"
create_dynamodb_table "${DDB_TABLE_MANAGEMENT_ACCOUNT_CLIENTS}" "documentId" "S"
create_dynamodb_table "${DDB_TABLE_WEBHOOK_RAW_EVENT}" "id" "S"
create_transaction_table_with_both_gsis
create_external_events_table_with_gsi
