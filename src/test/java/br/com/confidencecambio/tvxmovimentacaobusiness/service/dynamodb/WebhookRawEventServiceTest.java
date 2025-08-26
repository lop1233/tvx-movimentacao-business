package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.WebhookRawEvent;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.processing.WebhookRawEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class WebhookRawEventServiceTest extends ServiceIntegrationBaseToDynamodbTest {

    private WebhookRawEventService service;
    private DynamoDbTable<WebhookRawEvent> mockTable;

    @BeforeEach
    void setUp() {
        DynamoDbEnhancedClient enhancedClient = mock(DynamoDbEnhancedClient.class);
        DynamoDbClient dynamoDbClient = mock(DynamoDbClient.class);
        DynamoTablesProperties tablesProperties = mock(DynamoTablesProperties.class);
        DynamoTablesProperties.Names names = mock(DynamoTablesProperties.Names.class);
        mockTable = mock(DynamoDbTable.class);

        when(tablesProperties.getNames()).thenReturn(names);
        when(names.getWebhookRawEvent()).thenReturn("WebhookTable");
        when(enhancedClient.table(eq("WebhookTable"), any(TableSchema.class))).thenReturn(mockTable);

        service = new WebhookRawEventService(enhancedClient, dynamoDbClient, tablesProperties);
    }

    @Test
    void testSaveRawWithoutException() {
        assertDoesNotThrow(() -> service.saveRaw("tx123", "CASHIN", "{\"json\":true}"));
        verify(mockTable, atLeastOnce()).putItem(any(WebhookRawEvent.class));
    }

    @Test
    void testResolveTableNameThrowsWhenMissing() {
        DynamoTablesProperties emptyProps = mock(DynamoTablesProperties.class);
        DynamoTablesProperties.Names emptyNames = mock(DynamoTablesProperties.Names.class);
        when(emptyProps.getNames()).thenReturn(emptyNames);
        when(emptyNames.getWebhookRawEvent()).thenReturn(null);

        NullPointerException ex = assertThrows(
                NullPointerException.class,
                () -> WebhookRawEventService.resolveTableName(emptyProps)
        );
        assertTrue(ex.getMessage().contains("dynamodb.tables.names.webhook-raw-event"));
    }
}
