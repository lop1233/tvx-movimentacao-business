package br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import lombok.AllArgsConstructor;
import lombok.Builder;

@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "rawJson")
public class WebhookRawEvent {

    @EqualsAndHashCode.Include
    private String id;
    private String transactionId;
    private String callbackType;
    private String rawJson;
    private String receivedAt;

    @DynamoDbPartitionKey
    public String getId() {
        return id;
    }

    @DynamoDbAttribute("transactionId")
    public String getTransactionId() {
        return transactionId;
    }

    @DynamoDbAttribute("callbackType")
    public String getCallbackType() {
        return callbackType;
    }

    @DynamoDbAttribute("rawJson")
    public String getRawJson() {
        return rawJson;
    }

    @DynamoDbAttribute("receivedAt")
    public String getReceivedAt() {
        return receivedAt;
    }
}
