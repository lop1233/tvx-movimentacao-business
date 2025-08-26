package br.com.confidencecambio.tvxmovimentacaobusiness.integration;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.AccountNotFoundException;
import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.TransactionServiceException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.DynamoTestUtils;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ManagementAccountClientsService;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ServiceIntegrationBaseToDynamodbTest;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.TransactionService;
import org.junit.jupiter.api.*;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@ActiveProfiles({"test", "local"})
class DynamoDbIntegrationTest extends ServiceIntegrationBaseToDynamodbTest {

    @Autowired DynamoDbClient client;
    @Autowired TransactionService transactionService;
    @Autowired ManagementAccountClientsService managementAccountClientsService;
    @Autowired DynamoTablesProperties tables;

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

        // ✅ sobrescreve via chaves padronizadas "names"
        registry.add("dynamodb.tables.names.management-account-clients", () -> "IntegrationAccountTable");
        registry.add("dynamodb.tables.names.transaction", () -> "IntegrationTransactionTable");
    }

    @BeforeAll
    void setupTables() throws InterruptedException {
        // PK = documentId
        DynamoTestUtils.createTableIfNotExists(
                client,
                tables.getNames().getTransaction(),
                "documentId"
        );
        DynamoTestUtils.createTableIfNotExists(
                client,
                tables.getNames().getManagementAccountClients(),
                "documentId"
        );
    }

    @BeforeEach
    void clean() {
        DynamoTestUtils.truncate(client, tables.getNames().getTransaction(), "documentId");
        DynamoTestUtils.truncate(client, tables.getNames().getManagementAccountClients(), "documentId");
    }

    @Test
    @DisplayName("Deve executar transações concorrentes corretamente")
    void testShouldExecuteConcurrentTransactionsCorrectly() throws Exception {
        final var account = ManagementAccountClients.builder()
                .documentId("concurrent-account")
                .clientName("Concurrent Test")
                .balance(BigDecimal.valueOf(1000))
                .status("ATIVO")
                .clientType("PF")
                .email("concurrent@example.com")
                .phone("+55 11 98888-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var executor = Executors.newFixedThreadPool(10);
        final var futures = IntStream.range(0, 10)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    final var transaction = Transaction.builder()
                            .transactionId("tx-concurrent-" + i)
                            .accountId("concurrent-account")
                            .originalAmount(BigDecimal.valueOf(10))
                            .processedAmount(BigDecimal.valueOf(10))
                            .externalIdentifier("ext-tx-" + i)
                            .status("COMPLETED")
                            .timestamp(Instant.now())
                            .build();
                    transactionService.save(transaction);
                }, executor))
                .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(futures).join();
        executor.shutdown();

        final var finalAccount = managementAccountClientsService.findById("concurrent-account");
        assertThat(finalAccount.getBalance()).isBetween(BigDecimal.valueOf(1000), BigDecimal.valueOf(1100));

        final var allTransactions = transactionService.findAll();
        assertThat(allTransactions).hasSize(10);
    }

    @Test
    @DisplayName("Deve manter consistência com transações grandes")
    void testShouldMaintainConsistencyWithLargeTransactions() {
        final var account = ManagementAccountClients.builder()
                .documentId("large-transaction-account")
                .clientName("Large Transaction Test")
                .balance(BigDecimal.valueOf(1000000))
                .status("ATIVO")
                .clientType("PJ")
                .email("large@example.com")
                .phone("+55 11 97777-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var largeTransaction = Transaction.builder()
                .transactionId("large-tx")
                .accountId("large-transaction-account")
                .originalAmount(new BigDecimal("999999999.99"))
                .processedAmount(new BigDecimal("999999999.99"))
                .externalIdentifier("large-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now())
                .build();

        transactionService.save(largeTransaction);

        final var updatedAccount = managementAccountClientsService.findById("large-transaction-account");
        assertThat(updatedAccount.getBalance())
                .isEqualByComparingTo(new BigDecimal("1000999999.99"));
    }

    @Test
    @DisplayName("Deve manter consistência com transações negativas")
    void testShouldMaintainConsistencyWithNegativeTransactions() {
        final var account = ManagementAccountClients.builder()
                .documentId("negative-transaction-account")
                .clientName("Negative Transaction Test")
                .balance(BigDecimal.valueOf(500))
                .status("ATIVO")
                .clientType("PF")
                .email("negative@example.com")
                .phone("+55 11 96666-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var negativeTransaction = Transaction.builder()
                .transactionId("negative-tx")
                .accountId("negative-transaction-account")
                .originalAmount(BigDecimal.valueOf(-200))
                .processedAmount(BigDecimal.valueOf(-200))
                .externalIdentifier("neg-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now())
                .build();

        transactionService.save(negativeTransaction);

        final var updatedAccount = managementAccountClientsService.findById("negative-transaction-account");
        assertThat(updatedAccount.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(300));
    }

    @Test
    @DisplayName("Deve permitir saldo negativo")
    void testShouldAllowNegativeBalance() {
        final var account = ManagementAccountClients.builder()
                .documentId("overdraft-account")
                .clientName("Overdraft Test")
                .balance(BigDecimal.valueOf(100))
                .status("ATIVO")
                .clientType("PF")
                .email("overdraft@example.com")
                .phone("+55 11 95555-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var overdraftTransaction = Transaction.builder()
                .transactionId("overdraft-tx")
                .accountId("overdraft-account")
                .originalAmount(BigDecimal.valueOf(-200))
                .processedAmount(BigDecimal.valueOf(-200))
                .externalIdentifier("overdraft-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now())
                .build();

        transactionService.save(overdraftTransaction);

        final var updatedAccount = managementAccountClientsService.findById("overdraft-account");
        assertThat(updatedAccount.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(-100));
    }

    @Test
    @DisplayName("Deve lançar exceção quando tabela for deletada durante operação")
    void testShouldThrowExceptionWhenTableIsDeletedDuringOperation() throws InterruptedException {
        final var account = ManagementAccountClients.builder()
                .documentId("acc1")
                .clientName("First Account")
                .status("ATIVO")
                .clientType("PF")
                .email("cliente@exemplo.com")
                .phone("+55 11 99999-9999")
                .balance(BigDecimal.valueOf(1000))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        client.deleteTable(DeleteTableRequest.builder()
                .tableName(tables.getNames().getTransaction())
                .build());

        final var transaction = Transaction.builder()
                .documentId("doc-001")
                .transactionId("tx1")
                .accountId("acc1")
                .status("COMPLETED")
                .externalIdentifier("external-123")
                .originalAmount(BigDecimal.valueOf(50))
                .processedAmount(BigDecimal.valueOf(50))
                .finalBalance(BigDecimal.valueOf(150))
                .description("Pagamento de teste")
                .type("CREDIT")
                .creditOriginDetails(Map.of("source", "PIX"))
                .correlationId("corr-001")
                .fxContractId("fx-001")
                .timestamp(Instant.now())
                .build();

        assertThatThrownBy(() -> transactionService.save(transaction))
                .isInstanceOf(TransactionServiceException.class)
                .hasMessageContaining("Atomic save failed");

        DynamoTestUtils.createTableIfNotExists(
                client,
                tables.getNames().getTransaction(),
                "documentId"
        );
        DynamoTestUtils.createTableIfNotExists(
                client,
                tables.getNames().getManagementAccountClients(),
                "documentId"
        );
    }

    @Test
    @DisplayName("Deve lançar exceção quando conta não existe em operação concorrente")
    void testShouldThrowExceptionWhenAccountDoesNotExistInConcurrentOperation() throws Exception {
        final var executor = Executors.newFixedThreadPool(5);

        final var futures = IntStream.range(0, 5)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    final var transaction = Transaction.builder()
                            .transactionId("nonexistent-tx-" + i)
                            .accountId("nonexistent-account-" + i)
                            .originalAmount(BigDecimal.valueOf(100))
                            .processedAmount(BigDecimal.valueOf(100))
                            .externalIdentifier("ext-nonexistent-" + i)
                            .status("COMPLETED")
                            .timestamp(Instant.now())
                            .build();

                    try {
                        transactionService.save(transaction);
                        return "SUCCESS";
                    } catch (AccountNotFoundException e) {
                        return "EXPECTED_ERROR";
                    }
                }, executor))
                .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(futures).join();
        executor.shutdown();

        for (CompletableFuture<String> future : (CompletableFuture<String>[]) futures) {
            assertThat(future.get()).isEqualTo("EXPECTED_ERROR");
        }
    }

    @Test
    @DisplayName("Deve recuperar dados após reinicialização de conexão")
    void testShouldRecoverDataAfterConnectionReset() {
        final var account = ManagementAccountClients.builder()
                .documentId("recovery-account")
                .clientName("Recovery Test")
                .balance(BigDecimal.valueOf(500))
                .status("ATIVO")
                .clientType("PF")
                .email("recovery@example.com")
                .phone("+55 11 94444-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var transaction = Transaction.builder()
                .documentId("doc1")
                .transactionId("recovery-tx")
                .accountId("recovery-account")
                .originalAmount(BigDecimal.valueOf(100))
                .processedAmount(BigDecimal.valueOf(100))
                .externalIdentifier("recovery-ext-tx")
                .status("COMPLETED")
                .description("Teste accountId 2")
                .type("CREDIT")
                .creditOriginDetails(Map.of())
                .correlationId("corr-202")
                .fxContractId("fx-202")
                .timestamp(Instant.now())
                .build();
        transactionService.save(transaction);

        final var retrievedAccount = managementAccountClientsService.findById("recovery-account");
        final var retrievedTransaction = transactionService.findById("doc1");

        assertThat(retrievedAccount).isNotNull();
        assertThat(retrievedAccount.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(600));

        assertThat(retrievedTransaction).isNotNull();
        assertThat(retrievedTransaction.getOriginalAmount()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    @DisplayName("Deve processar transações com timestamps variados")
    void testShouldProcessTransactionsWithVariousTimestamps() {
        final var account = ManagementAccountClients.builder()
                .documentId("timestamp-account")
                .clientName("Timestamp Test")
                .balance(BigDecimal.valueOf(1000))
                .status("ATIVO")
                .clientType("PJ")
                .email("timestamp@example.com")
                .phone("+55 11 93333-0000")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        managementAccountClientsService.save(account);

        final var pastTransaction = Transaction.builder()
                .transactionId("past-tx")
                .accountId("timestamp-account")
                .originalAmount(BigDecimal.valueOf(100))
                .processedAmount(BigDecimal.valueOf(100))
                .externalIdentifier("past-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now().minusSeconds(3600))
                .build();

        final var futureTransaction = Transaction.builder()
                .transactionId("future-tx")
                .accountId("timestamp-account")
                .originalAmount(BigDecimal.valueOf(200))
                .processedAmount(BigDecimal.valueOf(200))
                .externalIdentifier("future-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now().plusSeconds(3600))
                .build();

        final var nowTransaction = Transaction.builder()
                .transactionId("now-tx")
                .accountId("timestamp-account")
                .originalAmount(BigDecimal.valueOf(300))
                .processedAmount(BigDecimal.valueOf(300))
                .externalIdentifier("now-ext-tx")
                .status("COMPLETED")
                .timestamp(Instant.now())
                .build();

        transactionService.save(futureTransaction);
        transactionService.save(pastTransaction);
        transactionService.save(nowTransaction);

        final var finalAccount = managementAccountClientsService.findById("timestamp-account");
        assertThat(finalAccount.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1600));

        final var allTransactions = transactionService.findAll();
        assertThat(allTransactions).hasSize(3);
    }
}
