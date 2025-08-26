package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ExternalEventsServiceUnitTest {

    @Mock
    private DynamoDbEnhancedClient enhancedClient;

    @Mock
    private DynamoDbClient dynamoDbClient;

    @Mock
    private DynamoTablesProperties tables;

    @Mock
    private DynamoTablesProperties.Names names;

    private ExternalEventsService externalEventsService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // ✅ agora usa getters tipados
        when(tables.getNames()).thenReturn(names);
        when(names.getExternalEvents()).thenReturn("test-external-events-table");

        externalEventsService = new ExternalEventsService(enhancedClient, dynamoDbClient, tables);
    }

    @Test
    @DisplayName("Deve inicializar corretamente")
    void testShouldInitializeCorrectly() {
        assertThat(externalEventsService).isNotNull();
    }

    @Test
    @DisplayName("Deve criar instância com parâmetros corretos")
    void testShouldCreateInstanceWithCorrectParameters() {
        final var service = new ExternalEventsService(enhancedClient, dynamoDbClient, tables);
        assertThat(service).isNotNull();
    }

    @Test
    @DisplayName("Deve validar tipo correto de herança")
    void testShouldValidateCorrectInheritanceType() {
        assertThat(externalEventsService).isInstanceOf(GenericDynamoDbService.class);
    }
}
