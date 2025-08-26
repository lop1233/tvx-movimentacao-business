package br.com.confidencecambio.tvxmovimentacaobusiness.commons.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;

@Slf4j
@Configuration
@EnableConfigurationProperties(DynamoTablesProperties.class)
public class AWSConfiguration {

    private static final String LOCALSTACK_URL = "http://localhost:4566";
    private final String accessKey = System.getenv().getOrDefault("AWS_ACCESS_KEY_ID", "test-key");
    private final String secretKey = System.getenv().getOrDefault("AWS_SECRET_ACCESS_KEY", "test-secret");

    @Value("${aws.region:sa-east-1}")
    private String region;

    @Value("${aws.dynamodb.endpoint:}")
    private String endpoint;

    @Bean
    @Primary
    @Profile({"local", "test"})
    AwsCredentialsProvider localCredentialsProvider(
            ) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)
        );
    }

    @Bean
    @Profile({"!local", "!test"})
    AwsCredentialsProvider defaultCredentialsProvider() {
        return DefaultCredentialsProvider.create();
    }

    @Bean
    @Primary
    @Profile({"local", "test"})
    DynamoDbClient localDynamoDbClient(final AwsCredentialsProvider localCredentialsProvider) {
        return DynamoDbClient.builder()
                .region(Region.of(region))
                .endpointOverride(URI.create(endpoint.isBlank() ? LOCALSTACK_URL : endpoint))
                .credentialsProvider(localCredentialsProvider)
                .build();
    }

    @Bean
    @Profile({"!local", "!test"})
    DynamoDbClient dynamoDbClient(final AwsCredentialsProvider defaultCredentialsProvider) {
        var builder = DynamoDbClient.builder()
                .region(Region.of(region))
                .credentialsProvider(defaultCredentialsProvider);

        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    @Bean
    @Primary
    @Profile({"local", "test"})
    DynamoDbEnhancedClient localDynamoDbEnhancedClient(final DynamoDbClient localDynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(localDynamoDbClient)
                .build();
    }

    @Bean
    @Profile({"!local", "!test"})
    DynamoDbEnhancedClient dynamoDbEnhancedClient(final DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
    }
}
