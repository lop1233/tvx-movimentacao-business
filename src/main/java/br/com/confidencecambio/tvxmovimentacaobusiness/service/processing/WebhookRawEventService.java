package br.com.confidencecambio.tvxmovimentacaobusiness.service.processing;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.WebhookRawEvent;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.GenericDynamoDbService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@Slf4j
public class WebhookRawEventService extends GenericDynamoDbService<WebhookRawEvent> {

    public WebhookRawEventService(
            @Qualifier("dynamoDbEnhancedClient") final DynamoDbEnhancedClient enhancedClient,
            final DynamoDbClient dynamoDbClient,
            final DynamoTablesProperties tables
    ) {
        super(
                Objects.requireNonNull(enhancedClient, "enhancedClient must not be null"),
                Objects.requireNonNull(dynamoDbClient, "dynamoDbClient must not be null"),
                WebhookRawEvent.class,
                resolveTableName(tables)
        );
    }

    public static String resolveTableName(final DynamoTablesProperties tables) {
        Objects.requireNonNull(tables, "tables must not be null");
        Objects.requireNonNull(tables.getNames(), "dynamodb.tables.names must be configured");
        return Objects.requireNonNull(
                tables.getNames().getWebhookRawEvent(),
                "Property 'dynamodb.tables.names.webhook-raw-event' is missing or not initialized"
        );
    }

    public void saveRaw(final String transactionId, final String callbackType, final String rawJson) {
        WebhookRawEvent rawEvent = WebhookRawEvent.builder()
                .id(UUID.randomUUID().toString())
                .transactionId(transactionId)
                .callbackType(callbackType)
                .rawJson(rawJson)
                .receivedAt(Instant.now().toString())
                .build();

        save(rawEvent);
        log.info("Evento Webhook persistido com sucesso: {}", rawEvent.getId());
    }
}
