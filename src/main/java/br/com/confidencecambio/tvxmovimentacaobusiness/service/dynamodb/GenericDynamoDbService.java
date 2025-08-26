package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.DynamoDbRepositoryException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Serviço genérico para operações com DynamoDB usando:
 * - Enhanced Client (CRUD simples com POJOs)
 * - Low-level Client (operações avançadas: TransactWrite, Query cru, etc.)
 */
public class GenericDynamoDbService<T> {

    protected final DynamoDbTable<T> table;
    protected final String tableName;
    private final DynamoDbClient lowLevelClient;

    public GenericDynamoDbService(final DynamoDbEnhancedClient enhancedClient,
                                  final DynamoDbClient lowLevelClient,
                                  final Class<T> entityClass,
                                  final String tableName) {

        this.table = Objects.requireNonNull(enhancedClient, "enhancedClient must not be null")
                .table(Objects.requireNonNull(tableName, "tableName must not be null"),
                        TableSchema.fromBean(Objects.requireNonNull(entityClass, "entityClass must not be null")));
        this.lowLevelClient = Objects.requireNonNull(lowLevelClient, "lowLevelClient must not be null");
        this.tableName = tableName;
    }

    private DynamoDbClient lowLevelClient() {
        return lowLevelClient;
    }

    public void save(final T entity) {
        run(() -> table.putItem(entity));
    }

    public T findById(final String key) {
        return get(() -> table.getItem(r -> r.key(k -> k.partitionValue(key))));
    }

    public List<T> findAll() {
        return get(() -> table.scan().items().stream().toList());
    }

    public void deleteById(final String key) {
        run(() -> table.deleteItem(r -> r.key(k -> k.partitionValue(key))));
    }

    public List<T> findBy(final Expression filterExpression) {
        return get(() -> table.scan(ScanEnhancedRequest.builder()
                        .filterExpression(filterExpression)
                        .build())
                .items()
                .stream()
                .toList());
    }

    public void transactWrite(final Consumer<TransactWriteItemsRequest.Builder> builderConsumer) {
        run(() -> {
            TransactWriteItemsRequest.Builder tx = TransactWriteItemsRequest.builder();
            builderConsumer.accept(tx);
            lowLevelClient().transactWriteItems(tx.build());
        });
    }

    public List<Map<String, AttributeValue>> queryRaw(final QueryRequest request) {
        return get(() -> lowLevelClient().queryPaginator(request)
                .stream()
                .flatMap(r -> r.items().stream())
                .toList());
    }

    private static void run(final Runnable action) {
        try {
            action.run();
        } catch (DynamoDbException e) {
            throw new DynamoDbRepositoryException(e.getMessage(), e);
        }
    }

    private static <R> R get(final Supplier<R> supplier) {
        try {
            return supplier.get();
        } catch (DynamoDbException e) {
            throw new DynamoDbRepositoryException(e.getMessage(), e);
        }
    }
}
