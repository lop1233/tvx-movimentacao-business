package br.com.confidencecambio.tvxmovimentacaobusiness.commons.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@Validated
@ConfigurationProperties(prefix = "dynamodb.tables")
public class DynamoTablesProperties {

    private String stage;
    private Names names = new Names();

    @Setter
    @Getter
    public static class Names {
        private String managementAccountClients;
        private String transaction;
        private String externalEvents;
        private String webhookRawEvent;

    }
}
