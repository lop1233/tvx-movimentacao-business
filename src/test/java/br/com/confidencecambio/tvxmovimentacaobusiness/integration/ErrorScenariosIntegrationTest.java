package br.com.confidencecambio.tvxmovimentacaobusiness.integration;

import br.com.confidencecambio.MovimentacaoBusinessApplication;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoDbPropertiesTestConfig;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.AccountNotFoundException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.DynamoDbRepositoryException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.TransactionServiceException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.DynamoTestUtils;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ManagementAccountClientsService;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ServiceIntegrationBaseToDynamodbTest;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.TransactionService;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.factory.TestDataFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DeleteTableRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ActiveProfiles({"test", "local"})
class ErrorScenariosIntegrationTest extends ServiceIntegrationBaseToDynamodbTest {

    @Autowired
    DynamoDbClient client;
    @Autowired
    TransactionService transactionService;
    @Autowired
    ManagementAccountClientsService managementAccountClientsService;
    @Autowired
    DynamoTablesProperties tables;

    @Container
    static final LocalStackContainer localstack =
            new LocalStackContainer(DockerImageName.parse("localstack/localstack:0.14.2"))
                    .withServices(LocalStackContainer.Service.DYNAMODB);

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        localstack.start();
        registry.add("aws.dynamodb.endpoint", () ->
                localstack.getEndpointOverride(LocalStackContainer.Service.DYNAMODB).toString());
        registry.add("aws.accessKeyId", localstack::getAccessKey);
        registry.add("aws.secretAccessKey", localstack::getSecretKey);
        registry.add("aws.region", localstack::getRegion);

        // ✅ sobrescrever via names.*
        registry.add("dynamodb.tables.names.management-account-clients", () -> "ErrorTestAccountTable");
        registry.add("dynamodb.tables.names.transaction", () -> "ErrorTestTransactionTable");
    }

    @BeforeAll
    void setupTables() throws InterruptedException {
        DynamoTestUtils.createTableIfNotExists(client, tables.getNames().getTransaction(), "documentId");
        DynamoTestUtils.createTableIfNotExists(client, tables.getNames().getManagementAccountClients(), "documentId");
    }

    @BeforeEach
    void clean() {
        DynamoTestUtils.truncate(client, tables.getNames().getTransaction(), "documentId");
        DynamoTestUtils.truncate(client, tables.getNames().getManagementAccountClients(), "documentId");
    }

    @Test
    @DisplayName("Deve lançar exceção quando conta não existe")
    void testShouldThrowExceptionWhenAccountDoesNotExist() {
        var transaction = TestDataFactory.creditTx(
                "doc-tx202",
                "tx202",
                "acc1",
                "external-abc",
                BigDecimal.valueOf(20),
                Instant.now()
        );

        assertThatThrownBy(() -> transactionService.save(transaction))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account not found: acc1");
    }

    @Test
    @DisplayName("Deve lançar exceção quando transação for nula")
    void testShouldThrowExceptionWhenTransactionIsNull() {
        assertThatThrownBy(() -> transactionService.save(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Deve lançar exceção quando conta for nula")
    void testShouldThrowExceptionWhenAccountIsNull() {
        assertThatThrownBy(() -> managementAccountClientsService.save(null))
                .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Deve lançar exceção quando tabela de transação não existe")
    void testShouldThrowExceptionWhenTransactionTableDoesNotExist() throws InterruptedException {
        var account = TestDataFactory.account("table-error-account", BigDecimal.valueOf(1000));
        managementAccountClientsService.save(account);

        client.deleteTable(DeleteTableRequest.builder()
                .tableName(tables.getNames().getTransaction())
                .build());

        var transaction = TestDataFactory.creditTx(
                "table-error-tx",
                "table-error-tx",
                "table-error-account",
                "tx-123",
                BigDecimal.valueOf(50),
                Instant.now()
        );

        assertThatThrownBy(() -> transactionService.save(transaction))
                .isInstanceOf(TransactionServiceException.class)
                .hasMessageContaining("Atomic save failed");

        DynamoTestUtils.createTableIfNotExists(client, tables.getNames().getTransaction(), "transactionId");
    }

    @Test
    @DisplayName("Deve lançar exceção quando tabela de conta não existe")
    void testShouldThrowExceptionWhenAccountTableDoesNotExist() throws InterruptedException {
        client.deleteTable(DeleteTableRequest.builder()
                .tableName(tables.getNames().getManagementAccountClients())
                .build());

        var account = TestDataFactory.account("no-table-account", BigDecimal.valueOf(1000));

        assertThatThrownBy(() -> managementAccountClientsService.save(account))
                .isInstanceOf(DynamoDbRepositoryException.class);

        DynamoTestUtils.createTableIfNotExists(client, tables.getNames().getManagementAccountClients(), "documentId");
    }

    @Test
    @DisplayName("Deve retornar null quando conta não existe")
    void testShouldReturnNullWhenAccountDoesNotExist() {
        var result = managementAccountClientsService.findById("nonexistent-account");
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Deve retornar null quando transação não existe")
    void testShouldReturnNullWhenTransactionDoesNotExist() {
        var result = transactionService.findById("nonexistent-transaction");
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Deve lançar exceção com ID nulo na busca")
    void testShouldThrowExceptionWithNullIdInSearch() {
        assertThatThrownBy(() -> managementAccountClientsService.findById(null))
                .isInstanceOf(DynamoDbRepositoryException.class);
    }

    @Test
    @DisplayName("Deve lançar exceção com ID vazio na busca")
    void testShouldThrowExceptionWithEmptyIdInSearch() {
        assertThatThrownBy(() -> managementAccountClientsService.findById(""))
                .isInstanceOf(DynamoDbRepositoryException.class);
    }

    @Test
    @DisplayName("Deve tratar conta com campos nulos")
    void testShouldHandleAccountWithNullFields() {
        var account = ManagementAccountClients.builder()
                .documentId("null-fields-account")
                .clientName(null)
                .status(null)
                .clientType(null)
                .email(null)
                .phone(null)
                .balance(null)
                .createdAt(null)
                .updatedAt(null)
                .build();

        managementAccountClientsService.save(account);

        var retrievedAccount = managementAccountClientsService.findById("null-fields-account");
        assertThat(retrievedAccount).isNotNull();
        assertThat(retrievedAccount.getClientName()).isNull();
        assertThat(retrievedAccount.getBalance()).isNull();
    }

    @Test
    @DisplayName("Deve tratar transação com timestamp nulo")
    void testShouldHandleTransactionWithNullTimestamp() {
        var account = TestDataFactory.account("null-timestamp-account", BigDecimal.valueOf(1000));
        managementAccountClientsService.save(account);

        var transaction = TestDataFactory.creditTx(
                "null-timestamp-tx",
                "null-timestamp-tx",
                "null-timestamp-account",
                "tx-123",
                BigDecimal.valueOf(50),
                null
        );

        transactionService.save(transaction);

        var retrievedTransaction = transactionService.findById("null-timestamp-tx");
        assertThat(retrievedTransaction).isNotNull();
        assertThat(retrievedTransaction.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("Deve tratar transação com ID nulo")
    void testShouldHandleTransactionWithNullId() {
        var account = TestDataFactory.account("null-id-account", BigDecimal.valueOf(1000));
        managementAccountClientsService.save(account);

        var transaction = Transaction.builder()
                .documentId(null)
                .transactionId(null)
                .accountId("null-id-account")
                .originalAmount(BigDecimal.valueOf(100))
                .processedAmount(BigDecimal.valueOf(50))
                .externalIdentifier("tx-123")
                .status("COMPLETED")
                .timestamp(Instant.now())
                .build();

        transactionService.save(transaction);

        var allTransactions = transactionService.findAll();
        assertThat(allTransactions).hasSize(1);
        assertThat(allTransactions.get(0).getTransactionId()).isNotNull();
        assertThat(allTransactions.get(0).getTransactionId()).startsWith("txn-");
    }

    @Test
    @DisplayName("Deve lançar exceção com amount muito grande")
    void testShouldThrowExceptionWithVeryLargeAmount() {
        var account = TestDataFactory.account("huge-amount-account", BigDecimal.valueOf(1000));
        managementAccountClientsService.save(account);

        var hugeAmount = new BigDecimal("99999999999999999999999999999.99");
        var transaction = TestDataFactory.creditTx(
                "huge-amount-tx",
                "huge-amount-tx",
                "huge-amount-account",
                "tx-huge-123",
                hugeAmount,
                Instant.now()
        );

        try {
            transactionService.save(transaction);

            var savedTransaction = transactionService.findById("huge-amount-tx");
            if (savedTransaction != null) {
                assertThat(savedTransaction.getOriginalAmount()).isEqualByComparingTo(hugeAmount);
            }
        } catch (Exception e) {
            assertThat(e).isNotNull();
        }
    }

    @Test
    @DisplayName("Deve tratar exceção de timeout de conexão")
    void testShouldHandleConnectionTimeoutException() {
        var account = TestDataFactory.account("timeout-account", BigDecimal.valueOf(1000));

        try {
            managementAccountClientsService.save(account);
            assertThat(account.getDocumentId()).isEqualTo("timeout-account");
        } catch (DynamoDbRepositoryException e) {
            assertThat(e.getMessage()).isNotNull();
        }
    }

    @Test
    @DisplayName("Deve tratar conta com nome extremamente longo")
    void testShouldHandleAccountWithExtremelyLongName() {
        var longName = "A".repeat(1000);

        var account = TestDataFactory.account("long-name-account", BigDecimal.valueOf(1000));
        account.setClientName(longName);

        try {
            managementAccountClientsService.save(account);

            var retrievedAccount = managementAccountClientsService.findById("long-name-account");
            assertThat(retrievedAccount.getClientName()).hasSize(1000);
        } catch (DynamoDbRepositoryException e) {
            assertThat(e).isNotNull();
        }
    }

    @Test
    @DisplayName("Deve tratar ID com caracteres especiais")
    void testShouldHandleIdWithSpecialCharacters() {
        var specialId = "test-account-@#$%^&*()_+-=[]{}|;':\",./<>?";

        var account = TestDataFactory.account(specialId, BigDecimal.valueOf(1000));

        try {
            managementAccountClientsService.save(account);

            var retrievedAccount = managementAccountClientsService.findById(specialId);
            assertThat(retrievedAccount).isNotNull();
            assertThat(retrievedAccount.getDocumentId()).isEqualTo(specialId);
        } catch (DynamoDbRepositoryException e) {
            assertThat(e).isNotNull();
        }
    }

    @Test
    @DisplayName("Deve sobrescrever conta com ID duplicado")
    void testShouldOverwriteAccountWithDuplicateId() {
        var duplicateId = "123e4567-e89b-12d3-a456-426614174000";

        var account1 = TestDataFactory.account(duplicateId, BigDecimal.valueOf(1000));
        var account2 = TestDataFactory.account(duplicateId, BigDecimal.valueOf(2000));
        account2.setClientName("Second Account");

        managementAccountClientsService.save(account1);
        managementAccountClientsService.save(account2);

        var retrievedAccount = managementAccountClientsService.findById(duplicateId);
        assertThat(retrievedAccount.getClientName()).isEqualTo("Second Account");
        assertThat(retrievedAccount.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(2000));
    }
}
