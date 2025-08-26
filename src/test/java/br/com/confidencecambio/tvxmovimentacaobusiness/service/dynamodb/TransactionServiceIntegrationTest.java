package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.MovimentacaoBusinessApplication;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoDbPropertiesTestConfig;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.AccountNotFoundException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.TransactionServiceException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.factory.TestDataFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@ActiveProfiles({"test", "local"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TransactionServiceIntegrationTest extends ServiceIntegrationBaseToDynamodbTest {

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

        // ✅ propriedades de nomes de tabelas padronizadas
        registry.add("dynamodb.tables.names.management-account-clients", () -> "ManagementAccountClientsTable");
        registry.add("dynamodb.tables.names.transaction", () -> "TransactionTable");
    }

    @Autowired
    DynamoDbClient client;
    @Autowired
    TransactionService transactionService;
    @Autowired
    ManagementAccountClientsService managementAccountClientsService;
    @Autowired
    DynamoTablesProperties tables;

    @BeforeAll
    void setupTables() throws InterruptedException {
        final String transactionTable = tables.getNames().getTransaction();
        final String accountTable = tables.getNames().getManagementAccountClients();

        DynamoTestUtils.createTableIfNotExists(client, transactionTable, "documentId");
        DynamoTestUtils.createTableIfNotExists(client, accountTable, "documentId");

        DynamoTestUtils.createIndexIfNotExists(client, transactionTable,
                "externalIdentifier-timestamp-index", "externalIdentifier", "timestamp");
        DynamoTestUtils.createIndexIfNotExists(client, transactionTable,
                "accountId-timestamp-index", "accountId", "timestamp");
        DynamoTestUtils.createIndexIfNotExists(client, transactionTable,
                "fxContractId-timestamp-index", "fxContractId", "timestamp");
    }

    @BeforeEach
    void cleanTables() {
        DynamoTestUtils.truncate(client, tables.getNames().getTransaction(), "documentId");
        DynamoTestUtils.truncate(client, tables.getNames().getManagementAccountClients(), "documentId");
    }

    @Test
    @DisplayName("Deve salvar transação e atualizar saldo da conta")
    void testSaveTransactionAndUpdateAccountBalance() {
        managementAccountClientsService.save(TestDataFactory.account("acc1", BigDecimal.valueOf(100)));

        final var transaction = TestDataFactory.creditTx(
                "doc-001", "tx1", "acc1", "external-123",
                BigDecimal.valueOf(50), Instant.now(),
                BigDecimal.valueOf(150), "Pagamento de teste"
        );

        transactionService.save(transaction);

        assertThat(transactionService.findById("doc-001")).isNotNull();
        assertThat(managementAccountClientsService.findById("acc1").getBalance())
                .isEqualByComparingTo("150");
    }

    @Test
    @DisplayName("Deve executar fluxo completo CRUD de transação")
    void testExecuteCompleteTransactionCrudFlow() {
        managementAccountClientsService.save(TestDataFactory.account("acc1", BigDecimal.valueOf(1000)));

        final var tx = TestDataFactory.creditTx(
                "doc-002", "tx2", "acc1", "tx-123",
                BigDecimal.valueOf(25), Instant.now(),
                BigDecimal.valueOf(125), "Compra online"
        );

        transactionService.save(tx);

        assertThat(transactionService.findById("doc-002")).isNotNull();
        assertThat(transactionService.findAll())
                .extracting(Transaction::getTransactionId)
                .contains("tx2");

        transactionService.deleteById("doc-002");
        assertThat(transactionService.findById("doc-002")).isNull();
    }

    @Test
    @DisplayName("Deve lançar exceção quando transação for nula")
    void testThrowWhenTransactionIsNull() {
        assertThatThrownBy(() -> transactionService.save(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Deve lançar exceção quando conta não for encontrada")
    void testThrowWhenAccountNotFound() {
        final var tx = TestDataFactory.debitTx(
                "doc-missing", "t1", "a1", "not-found-001",
                BigDecimal.TEN, Instant.now(),
                BigDecimal.TEN, "Transferência inválida"
        );

        assertThatThrownBy(() -> transactionService.save(tx))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account not found: a1");
    }

    @Test
    @DisplayName("Deve lançar exceção quando salvar transação falhar")
    void testThrowWhenSaveTransactionFails() {
        managementAccountClientsService.save(TestDataFactory.account("acc1", BigDecimal.valueOf(1000)));

        final var tx = TestDataFactory.debitTx(
                "doc-boom1", "boom1", "acc1", "boom-ext",
                BigDecimal.ONE, Instant.now(),
                BigDecimal.ONE, "Teste falha salvar"
        );

        client.deleteTable(DeleteTableRequest.builder()
                .tableName(tables.getNames().getTransaction())
                .build());

        assertThatThrownBy(() -> transactionService.save(tx))
                .isInstanceOf(TransactionServiceException.class)
                .hasMessageContaining("Atomic save failed");

        try {
            setupTables();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @DisplayName("Deve tratar saldo nulo como zero")
    void testTreatNullBalanceAsZero() {
        managementAccountClientsService.save(TestDataFactory.account("acc2", null));

        final var tx = TestDataFactory.debitTx(
                "doc-null-balance", "t1", "acc2", "tx-123",
                BigDecimal.ONE, Instant.now(),
                BigDecimal.ONE, "Teste saldo nulo"
        );

        transactionService.save(tx);

        assertThat(managementAccountClientsService.findById("acc2").getBalance())
                .isEqualByComparingTo("1");
    }

    @Test
    @DisplayName("Deve encontrar transações pelo externalIdentifier ordenado")
    void testFindByExternalIdentifierOrdered() {
        managementAccountClientsService.save(TestDataFactory.account("acc1", BigDecimal.valueOf(100)));

        String externalId = "external-abc";

        transactionService.save(TestDataFactory.creditTx(
                "doc-tx101", "tx101", "acc1", externalId,
                BigDecimal.TEN, Instant.now().minusSeconds(60)
        ));

        transactionService.save(TestDataFactory.creditTx(
                "doc-tx102", "tx102", "acc1", externalId,
                BigDecimal.valueOf(20), Instant.now()
        ));

        var results = transactionService.findByExternalIdentifierOrdered(externalId, true);
        assertThat(results).hasSize(2);
    }

    @Test
    @DisplayName("Deve encontrar transações pelo accountId ordenado")
    void testFindByAccountIdOrdered() {
        managementAccountClientsService.save(TestDataFactory.account("acc1", BigDecimal.valueOf(100)));

        transactionService.save(TestDataFactory.creditTx(
                "doc-tx201", "tx201", "acc1", "external-abc",
                BigDecimal.TEN, Instant.now().minusSeconds(60)
        ));

        transactionService.save(TestDataFactory.creditTx(
                "doc-tx202", "tx202", "acc1", "external-abc",
                BigDecimal.valueOf(20), Instant.now()
        ));

        var results = transactionService.findByAccountIdOrdered("acc1", true);
        assertThat(results).hasSize(2);
    }
}
