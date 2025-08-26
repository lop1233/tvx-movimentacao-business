package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;


import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;


@ActiveProfiles({"test", "local"})
class ManagementAccountClientsServiceIntegrationTest extends ServiceIntegrationBaseToDynamodbTest {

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
    }

    @Autowired
    DynamoDbClient client;
    @Autowired
    ManagementAccountClientsService service;
    @Autowired
    DynamoTablesProperties tables;

    @BeforeAll
    void setupTables() throws InterruptedException {
        DynamoTestUtils.createTableIfNotExists(
                client,
                tables.getNames().getManagementAccountClients(),
                "documentId"
        );
    }

    @Test
    @DisplayName("Deve executar fluxo completo CRUD de conta")
    void testShouldExecuteCompleteAccountCrudFlow() {
        final var account = ManagementAccountClients.builder()
                .documentId("acc1")
                .clientName("Rodolfo")
                .status("ATIVO")
                .clientType("PF")
                .email("cliente@exemplo.com")
                .phone("+55 11 99999-9999")
                .balance(BigDecimal.valueOf(1000))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        service.save(account);

        final var foundAccount = service.findById("acc1");
        assertThat(foundAccount).isNotNull();
        assertThat(foundAccount.getDocumentId()).isEqualTo("acc1");
        assertThat(foundAccount.getClientName()).isEqualTo("Rodolfo");
        assertThat(foundAccount.getBalance()).isEqualTo(BigDecimal.valueOf(1000));

        final var allAccounts = service.findAll();
        assertThat(allAccounts).hasSize(1);
        assertThat(allAccounts.get(0).getDocumentId()).isEqualTo("acc1");

        service.deleteById("acc1");
        assertThat(service.findAll()).isEmpty();
    }
}
