package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.AccountNotFoundException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceUnitTest {

    @Mock
    private DynamoDbEnhancedClient enhancedClient;

    @Mock
    private DynamoDbClient dynamoDbClient;

    @Mock
    private ManagementAccountClientsService managementAccountClientsService;

    @Mock
    private DynamoTablesProperties tables;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // ✅ usa o novo contrato de propriedades (getNames() + getters tipados)
        DynamoTablesProperties.Names names = mock(DynamoTablesProperties.Names.class);
        when(tables.getNames()).thenReturn(names);
        when(names.getTransaction()).thenReturn("test-transaction-table");
        when(names.getManagementAccountClients()).thenReturn("test-managementAccountClients-table");

        transactionService = new TransactionService(
                enhancedClient, dynamoDbClient, managementAccountClientsService, tables
        );
    }

    @Test
    @DisplayName("Deve inicializar corretamente")
    void testShouldInitializeCorrectly() {
        assertThat(transactionService).isNotNull();
    }

    @Test
    @DisplayName("Deve criar instância com parâmetros corretos")
    void testShouldCreateInstanceWithCorrectParameters() {
        final var service = new TransactionService(
                enhancedClient, dynamoDbClient, managementAccountClientsService, tables
        );
        assertThat(service).isNotNull();
    }

    @Test
    @DisplayName("Deve validar tipo correto de herança")
    void testShouldValidateCorrectInheritanceType() {
        assertThat(transactionService).isInstanceOf(GenericDynamoDbService.class);
    }

    @Test
    @DisplayName("Deve lançar exceção quando transação for nula")
    void testShouldThrowExceptionWhenTransactionIsNull() {
        assertThatThrownBy(() -> transactionService.save(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Deve lançar AccountNotFoundException quando conta não existir")
    void testShouldThrowAccountNotFoundExceptionWhenAccountDoesNotExist() {
        final var transaction = Transaction.builder()
                .documentId("doc-tx202")
                .transactionId("tx202")
                .accountId("acc1")
                .status("COMPLETED")
                .externalIdentifier("external-abc")
                .originalAmount(BigDecimal.valueOf(20))
                .processedAmount(BigDecimal.valueOf(20))
                .finalBalance(BigDecimal.valueOf(20))
                .description("Teste accountId 2")
                .type("CREDIT")
                .creditOriginDetails(Map.of())
                .correlationId("corr-202")
                .fxContractId("fx-202")
                .timestamp(Instant.now())
                .build();

        when(managementAccountClientsService.findById("acc1")).thenReturn(null);

        assertThatThrownBy(() -> transactionService.save(transaction))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account not found: acc1");
    }
}
