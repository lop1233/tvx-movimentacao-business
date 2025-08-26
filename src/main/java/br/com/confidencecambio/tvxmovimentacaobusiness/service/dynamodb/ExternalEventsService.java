package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.ExternalEventRuntimeException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExternalEventsService extends GenericDynamoDbService<ExternalEvents> {

    public ExternalEventsService(final DynamoDbEnhancedClient enhancedClient,
                                 final DynamoDbClient dynamoDbClient,
                                 final DynamoTablesProperties tables) {
        super(
                Objects.requireNonNull(enhancedClient, "enhancedClient"),
                Objects.requireNonNull(dynamoDbClient, "dynamoDbClient"),
                ExternalEvents.class,
                Objects.requireNonNull(tables.getNames().getExternalEvents(), "externalEventsTableName")
        );
    }

    public List<ExternalEvents> findByExternalIdentifierOrdered(final String externalIdentifier,
                                                                final boolean ascending) {
        Objects.requireNonNull(externalIdentifier, "externalIdentifier must not be null");

        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName("externalIdentifier-timestamp-index")
                .keyConditionExpression("externalIdentifier = :extId")
                .expressionAttributeValues(Map.of(":extId", AttributeValue.fromS(externalIdentifier)))
                .scanIndexForward(ascending)
                .build();

        return queryRaw(request).stream()
                .map(attrs -> table.tableSchema().mapToItem(attrs))
                .toList();
    }

    @Override
    public void save(final ExternalEvents item) {
        Objects.requireNonNull(item, "item must not be null");
        prepareExternalEvents(item);

        try {
            super.save(item);
        } catch (RuntimeException e) {
            throw new ExternalEventRuntimeException(
                    "Erro ao salvar ExternalEvents com transactionId: " + item.getTransactionId(), e);
        }
    }

    private static void prepareExternalEvents(final ExternalEvents externalEvents) {
        externalEvents.setId(
                Optional.ofNullable(externalEvents.getId())
                        .orElseGet(() -> "ext-" + UUID.randomUUID())
        );
        externalEvents.setTimestamp(
                Optional.ofNullable(externalEvents.getTimestamp())
                        .orElseGet(Instant::now)
        );
    }
}
