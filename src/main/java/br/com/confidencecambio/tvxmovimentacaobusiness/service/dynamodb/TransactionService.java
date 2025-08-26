package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.AccountNotFoundException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.TransactionMappingException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.TransactionServiceException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
public class TransactionService extends GenericDynamoDbService<Transaction> {

    private final ManagementAccountClientsService managementAccountClientsService;
    private final String managementAccountClientsTable;

    public TransactionService(final DynamoDbEnhancedClient enhancedClient,
                              final DynamoDbClient dynamoDbClient,
                              final ManagementAccountClientsService managementAccountClientsService,
                              final DynamoTablesProperties tables) {
        super(
                Objects.requireNonNull(enhancedClient, "enhancedClient"),
                Objects.requireNonNull(dynamoDbClient, "dynamoDbClient"),
                Transaction.class,
                Objects.requireNonNull(tables.getNames().getTransaction(), "transactionTableName")
        );
        this.managementAccountClientsService = Objects.requireNonNull(
                managementAccountClientsService, "managementAccountClientsService");
        this.managementAccountClientsTable = Objects.requireNonNull(
                tables.getNames().getManagementAccountClients(),
                "managementAccountClientsTableName"
        );
    }

    public List<Transaction> findByAccountIdOrdered(final String accountId, final boolean ascending) {
        Objects.requireNonNull(accountId, "accountId must not be null");

        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName("accountId-timestamp-index")
                .keyConditionExpression("accountId = :accId")
                .expressionAttributeValues(Map.of(":accId", AttributeValue.fromS(accountId)))
                .scanIndexForward(ascending)
                .build();

        return queryRaw(request).stream()
                .map(attributes -> table.tableSchema().mapToItem(attributes))
                .toList();
    }

    public List<Transaction> findByExternalIdentifierOrdered(final String externalIdentifier, final boolean ascending) {
        Objects.requireNonNull(externalIdentifier, "externalIdentifier must not be null");

        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName("externalIdentifier-timestamp-index")
                .keyConditionExpression("externalIdentifier = :extId")
                .expressionAttributeValues(Map.of(":extId", AttributeValue.fromS(externalIdentifier)))
                .scanIndexForward(ascending)
                .build();

        return queryRaw(request).stream()
                .map(attributes -> table.tableSchema().mapToItem(attributes))
                .toList();
    }

    public List<Transaction> findByFxContractIdOrdered(final String fxContractId, final boolean ascending) {
        Objects.requireNonNull(fxContractId, "fxContractId must not be null");

        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName("fxContractId-timestamp-index")
                .keyConditionExpression("fxContractId = :fxId")
                .expressionAttributeValues(Map.of(":fxId", AttributeValue.fromS(fxContractId)))
                .scanIndexForward(ascending)
                .build();

        return queryRaw(request).stream()
                .map(attributes -> table.tableSchema().mapToItem(attributes))
                .toList();
    }

    @Override
    public void save(final Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction cannot be null");

        ManagementAccountClients managementAccountClients = Optional.ofNullable(managementAccountClientsService.findById
                        (transaction.getAccountId()))
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + transaction.getAccountId()));

        prepareTransaction(transaction);

        try {
            BigDecimal currentBalance = Optional.ofNullable(managementAccountClients.getBalance()).orElse
                    (BigDecimal.ZERO);
            BigDecimal newBalance = currentBalance.add(transaction.getProcessedAmount());
            transaction.setFinalBalance(newBalance);

            transactWrite(items -> items
                    .transactItems(
                            buildAccountUpdateItem(managementAccountClients, newBalance),
                            buildTransactionPutItem(transaction)
                    )
            );
        } catch (RuntimeException e) {
            log.error("Atomic save failed for transaction {}: {}", transaction.getTransactionId(), e.getMessage());
            throw new TransactionServiceException("Atomic save failed", e);
        }
    }

    private TransactWriteItem buildAccountUpdateItem(final ManagementAccountClients managementAccountClients,
                                                     final BigDecimal newBalance) {
        return TransactWriteItem.builder()
                .update(update -> update
                        .tableName(this.managementAccountClientsTable)
                        .key(Map.of("documentId", AttributeValue.fromS(managementAccountClients.getDocumentId())))
                        .updateExpression("SET balance = :newBalance")
                        .expressionAttributeValues(Map.of(
                                ":newBalance", AttributeValue.fromN(newBalance.toPlainString())
                        ))
                ).build();
    }

    private TransactWriteItem buildTransactionPutItem(final Transaction transaction) {
        return TransactWriteItem.builder()
                .put(put -> put
                        .tableName(tableName)
                        .item(mapperTransaction(transaction))
                ).build();
    }

    private static Map<String, AttributeValue> mapperTransaction(final Transaction transaction) {
        return transaction.toAttributeValueMap();
    }

    private static void prepareTransaction(final Transaction transaction) {
        transaction.setTransactionId(
                Optional.ofNullable(transaction.getTransactionId())
                        .orElseGet(() -> "txn-" + UUID.randomUUID())
        );
        transaction.setTimestamp(
                Optional.ofNullable(transaction.getTimestamp())
                        .orElseGet(Instant::now)
        );
        transaction.setDocumentId(
                Optional.ofNullable(transaction.getDocumentId())
                        .orElseGet(() -> UUID.randomUUID().toString())
        );
    }
}
