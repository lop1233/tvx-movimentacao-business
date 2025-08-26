package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.config.DynamoTablesProperties;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.Objects;
import java.util.UUID;

@Service
public class ManagementAccountClientsService extends GenericDynamoDbService<ManagementAccountClients> {

    public ManagementAccountClientsService(final DynamoDbEnhancedClient enhancedClient,
                                           final DynamoDbClient dynamoDbClient,
                                           final DynamoTablesProperties tables) {

        super(
                Objects.requireNonNull(enhancedClient, "enhancedClient não pode ser nulo"),
                Objects.requireNonNull(dynamoDbClient, "dynamoDbClient não pode ser nulo"),
                ManagementAccountClients.class,
                requireTableName(tables)
        );
    }

    private static String requireTableName(final DynamoTablesProperties tables) {
        Objects.requireNonNull(tables, "tables não pode ser nulo");
        Objects.requireNonNull(tables.getNames(), "dynamodb.tables.names não configurado");
        return Objects.requireNonNull(
                tables.getNames().getManagementAccountClients(),
                "Propriedade de tabela 'managementAccountClients' não configurada"
        );
    }

    @Override
    public void save(final ManagementAccountClients managementAccountClients) {
        Objects.requireNonNull(managementAccountClients, "managementAccountClients não pode ser nulo");

        if (!StringUtils.hasText(managementAccountClients.getDocumentId())) {
            managementAccountClients.setDocumentId(UUID.randomUUID().toString());
        }

        super.save(managementAccountClients);
    }
}
