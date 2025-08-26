package br.com.confidencecambio.tvxmovimentacaobusiness.commons.config;

import org.mockito.Mockito;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

@Configuration
@EnableConfigurationProperties(DynamoTablesProperties.class)
public class DynamoDbPropertiesTestConfig {

    @Bean
    @Qualifier("dynamoDbEnhancedClient")
    public DynamoDbEnhancedClient dynamoDbEnhancedClient() {
        return Mockito.mock(DynamoDbEnhancedClient.class);
    }

    @Bean
    @Qualifier("dynamoDbClient")
    public DynamoDbClient dynamoDbClient() {
        return Mockito.mock(DynamoDbClient.class);
    }
}
