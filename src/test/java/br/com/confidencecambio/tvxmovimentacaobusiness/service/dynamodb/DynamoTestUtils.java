package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.DynamoIndexCreationException;
import org.testcontainers.shaded.org.awaitility.Awaitility;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

public final class DynamoTestUtils {

    private static final long TIMEOUT_MILLIS = 10_000;
    private static final long POLL_INTERVAL_MILLIS = 150;

    private DynamoTestUtils() {}

    public static void createTableIfNotExists(
            final DynamoDbClient client,final  String table, final String pkAttr) throws InterruptedException {
        try {
            client.createTable(CreateTableRequest.builder()
                    .tableName(table)
                    .keySchema(KeySchemaElement.builder().attributeName(pkAttr).keyType(KeyType.HASH).build())
                    .attributeDefinitions(AttributeDefinition.builder().attributeName(pkAttr).attributeType(ScalarAttributeType.S).build())
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .build());
        } catch (ResourceInUseException ignored) {
            // tabela já existe
        }
        waitActive(client, table);
    }

    public static void waitActive(final DynamoDbClient client, final String table) {
        Callable<Boolean> isActive = () -> {
            DescribeTableResponse response = client.describeTable(
                    DescribeTableRequest.builder().tableName(table).build()
            );
            return response.table().tableStatus() == TableStatus.ACTIVE;
        };

        Awaitility.await()
                .atMost(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                .pollInterval(POLL_INTERVAL_MILLIS, TimeUnit.MILLISECONDS)
                .until(isActive);
    }

    public static void truncate(final DynamoDbClient client, final String table, final String pk) {
        ScanResponse scan = client.scan(ScanRequest.builder().tableName(table).attributesToGet(pk).build());
        for (Map<String, AttributeValue> item : scan.items()) {
            client.deleteItem(DeleteItemRequest.builder().tableName(table).key(item).build());
        }
    }

    public static void createIndexIfNotExists(final DynamoDbClient client,
                                              final String tableName,
                                              final String indexName,
                                              final String partitionKey,
                                              final String sortKey) throws InterruptedException {
        try {
            DescribeTableResponse describeResponse = client.describeTable(
                    DescribeTableRequest.builder().tableName(tableName).build()
            );

            boolean indexExists = describeResponse.table().globalSecondaryIndexes() != null
                    && describeResponse.table().globalSecondaryIndexes().stream()
                    .anyMatch(gsi -> gsi.indexName().equals(indexName));

            if (indexExists) {
                System.out.println("Index " + indexName + " already exists on table " + tableName);
                return;
            }

            System.out.println("Creating index " + indexName + " on table " + tableName);

            var existingAttributes = Optional.ofNullable(describeResponse.table().attributeDefinitions())
                    .orElseGet(java.util.ArrayList::new);

            boolean hasPartitionKey = existingAttributes.stream()
                    .anyMatch(attr -> attr.attributeName().equals(partitionKey));
            boolean hasSortKey = sortKey != null && existingAttributes.stream()
                    .anyMatch(attr -> attr.attributeName().equals(sortKey));

            var attributeDefinitionsBuilder = new java.util.ArrayList<>(existingAttributes);

            if (!hasPartitionKey) {
                attributeDefinitionsBuilder.add(AttributeDefinition.builder()
                        .attributeName(partitionKey)
                        .attributeType(ScalarAttributeType.S)
                        .build());
            }

            if (sortKey != null && !hasSortKey) {
                attributeDefinitionsBuilder.add(AttributeDefinition.builder()
                        .attributeName(sortKey)
                        .attributeType(ScalarAttributeType.S)
                        .build());
            }

            var keySchema = new java.util.ArrayList<KeySchemaElement>();
            keySchema.add(KeySchemaElement.builder().attributeName(partitionKey).keyType(KeyType.HASH).build());
            if (sortKey != null) {
                keySchema.add(KeySchemaElement.builder().attributeName(sortKey).keyType(KeyType.RANGE).build());
            }

            UpdateTableRequest updateTableRequest = UpdateTableRequest.builder()
                    .tableName(tableName)
                    .attributeDefinitions(attributeDefinitionsBuilder)
                    .globalSecondaryIndexUpdates(GlobalSecondaryIndexUpdate.builder()
                            .create(CreateGlobalSecondaryIndexAction.builder()
                                    .indexName(indexName)
                                    .keySchema(keySchema)
                                    .projection(Projection.builder()
                                            .projectionType(ProjectionType.ALL)
                                            .build())
                                    .provisionedThroughput(ProvisionedThroughput.builder()
                                            .readCapacityUnits(5L)
                                            .writeCapacityUnits(5L)
                                            .build())
                                    .build())
                            .build())
                    .build();

            client.updateTable(updateTableRequest);
            waitForIndexActive(client, tableName, indexName);

        } catch (RuntimeException ex) {
            throw new DynamoIndexCreationException("Failed to create GSI '" + indexName + "' on table '" + tableName + "'", ex);
        }
    }

    private static void waitForIndexActive(
            final DynamoDbClient client, final String tableName, final String indexName) {

        Callable<Boolean> isIndexActive = () -> {
            DescribeTableResponse response = client.describeTable(
                    DescribeTableRequest.builder().tableName(tableName).build()
            );

            var gsiList = response.table().globalSecondaryIndexes();
            if (gsiList != null) {
                return Boolean.valueOf(
                        gsiList.stream().anyMatch(gsi -> gsi.indexName().equals(indexName)
                                && gsi.indexStatus() == IndexStatus.ACTIVE)
                );
            }
            return Boolean.FALSE; // <- evita boxing automático
        };

        Awaitility.await()
                .atMost(60, TimeUnit.SECONDS)
                .pollInterval(500, TimeUnit.MILLISECONDS)
                .until(isIndexActive);

        System.out.println("Index " + indexName + " is ACTIVE");
    }

}
