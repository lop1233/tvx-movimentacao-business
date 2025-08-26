package br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@DynamoDbBean
public class ExternalEvents {

    private String id;
    private String transactionId;
    private BigDecimal originalAmount;
    private BigDecimal receivedAmount;
    private String externalIdentifier;
    private RecipientAccount recipientAccount;
    private Map<String, String> financialStatement;
    private String status;
    private String callbackType;
    private InstantPaymentTransaction instantPayment;
    private String mediator;
    private String version;
    @JsonIgnore
    private Instant timestamp;

    @DynamoDbPartitionKey
    public String getId() {
        return id;
    }

    @DynamoDbAttribute("externalIdentifier")
    @DynamoDbSecondaryPartitionKey(indexNames = "externalIdentifier-timestamp-index")
    public String getExternalIdentifier() {
        return externalIdentifier;
    }


    @DynamoDbAttribute("timestamp")
    @DynamoDbSecondarySortKey(indexNames = "externalIdentifier-timestamp-index")
    public Instant getTimestamp() {
        return timestamp;
    }


    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Data
    @DynamoDbBean
    public static class RecipientAccount {
        private String accountId;
    }

}
