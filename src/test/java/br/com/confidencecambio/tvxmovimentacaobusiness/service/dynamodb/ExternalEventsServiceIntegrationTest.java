package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.factory.TestDataFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalEventsServiceIntegrationTest extends ServiceIntegrationBaseToDynamodbTest {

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
        // Se quiser nome fixo para a tabela neste teste:
        // registry.add("dynamodb.tables.names.externalEvents", () -> "ExternalEventsTable");
    }

    @Autowired
    DynamoDbClient client;

    @Autowired
    ExternalEventsService service;

    @Autowired
    DynamoTablesProperties tables;

    @BeforeAll
    void setupTables() throws InterruptedException {
        final String tableName = tables.getNames().getExternalEvents();
        DynamoTestUtils.createTableIfNotExists(client, tableName, "id");
        DynamoTestUtils.createIndexIfNotExists(
                client,
                tableName,
                "externalIdentifier-timestamp-index",
                "externalIdentifier",
                "timestamp"
        );
    }

    @BeforeEach
    void clean() {
        final String tableName = tables.getNames().getExternalEvents();
        DynamoTestUtils.truncate(client, tableName, "id");
    }

    @Test
    @DisplayName("Deve executar fluxo completo CRUD de ExternalEvents")
    void testShouldExecuteCompleteExternalEventsCrudFlow() {
        final var event = TestDataFactory.externalEvent("123", "tx-123", "ext-abc", Instant.now());

        service.save(event);

        final var found = service.findById("123");            // PK = id
        assertThat(found).isNotNull();
        assertThat(found.getTransactionId()).isEqualTo("tx-123");
        assertThat(found.getOriginalAmount()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(found.getStatus()).isEqualTo("COMPLETED");

        final var allEvents = service.findAll();
        assertThat(allEvents).hasSize(1);
        assertThat(allEvents.getFirst().getTransactionId()).isEqualTo("tx-123");

        service.deleteById("123");                            // deleta pela PK
        assertThat(service.findAll()).isEmpty();
    }
    @Test
    @DisplayName("Deve buscar eventos por externalIdentifier em ordem ascendente e descendente")
    void testShouldFindByExternalIdentifierOrdered() {
        final var identifier = "external-abc-123";
        final var now = Instant.now();

        final var eventAsc  = TestDataFactory.externalEvent("id-asc",  "tx-asc",  identifier, now.minusSeconds(60));
        final var eventDesc = TestDataFactory.externalEvent("id-desc", "tx-desc", identifier, now);

        service.save(eventAsc);
        service.save(eventDesc);

        final var ascendingList  = service.findByExternalIdentifierOrdered(identifier, true);
        final var descendingList = service.findByExternalIdentifierOrdered(identifier, false);

        assertThat(ascendingList).hasSize(2);
        assertThat(descendingList).hasSize(2);
        assertThat(ascendingList.getFirst().getTransactionId()).isEqualTo("tx-asc");
        assertThat(descendingList.getFirst().getTransactionId()).isEqualTo("tx-desc");
    }
}
