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

class ManagementAccountClientsServiceUnitTest {

    @Mock
    private DynamoDbEnhancedClient enhancedClient;

    @Mock
    private DynamoDbClient dynamoDbClient;

    @Mock
    private DynamoTablesProperties tables;

    private ManagementAccountClientsService managementAccountClientsService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mock do objeto tipado de nomes de tabelas
        DynamoTablesProperties.Names names = new DynamoTablesProperties.Names();
        names.setManagementAccountClients("test-managementAccountClients-table");
        when(tables.getNames()).thenReturn(names);

        managementAccountClientsService = new ManagementAccountClientsService(enhancedClient, dynamoDbClient, tables);
    }

    @Test
    @DisplayName("Deve inicializar corretamente")
    void testShouldInitializeCorrectly() {
        assertThat(managementAccountClientsService).isNotNull();
    }

    @Test
    @DisplayName("Deve criar instância com parâmetros corretos")
    void testShouldCreateInstanceWithCorrectParameters() {
        final var service = new ManagementAccountClientsService(enhancedClient, dynamoDbClient, tables);
        assertThat(service).isNotNull();
    }

    @Test
    @DisplayName("Deve validar tipo correto de herança")
    void testShouldValidateCorrectInheritanceType() {
        assertThat(managementAccountClientsService).isInstanceOf(GenericDynamoDbService.class);
    }
}
