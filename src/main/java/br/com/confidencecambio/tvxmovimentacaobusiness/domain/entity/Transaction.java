package br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @JsonIgnore
    private String documentId;
    private String transactionId;
    private String status;
    private String externalIdentifier;
    private String accountId;
    private BigDecimal originalAmount;
    private BigDecimal processedAmount;
    private BigDecimal finalBalance;
    private String description;
    private String fxContractId;
    private String correlationId;
    private String type;
    private Map<String, String> creditOriginDetails;
    @JsonIgnore
    private Instant timestamp;


    @DynamoDbPartitionKey
    @DynamoDbAttribute("documentId")
    public String getDocumentId() {
        return documentId;
    }

    @DynamoDbSecondarySortKey(indexNames = {"fxContractId-timestamp-index",
    "accountId-timestamp-index",
    "externalIdentifier-timestamp-index"})
    @DynamoDbAttribute("timestamp")
    public Instant getTimestamp() {
        return timestamp;
    }

    @DynamoDbAttribute("transactionId")
    public String getTransactionId() {
        return transactionId;
    }

    @DynamoDbAttribute("status")
    public String getStatus() {
        return status;
    }

    @DynamoDbAttribute("type")
    public String getType() {
        return type;
    }

    @DynamoDbAttribute("original_amount")
    public BigDecimal getOriginalAmount() {
        return originalAmount;
    }

    @DynamoDbAttribute("received_amount")
    public BigDecimal getProcessedAmount() {
        return processedAmount;
    }

    @DynamoDbAttribute("final_balance")
    public BigDecimal getFinalBalance() {
        return finalBalance;
    }

    @DynamoDbAttribute("description")
    public String getDescription() {
        return description;
    }

    @DynamoDbAttribute("accountId")
    @DynamoDbSecondaryPartitionKey(indexNames = "accountId-timestamp-index")
    public String getAccountId() {
        return accountId;
    }

    @DynamoDbAttribute("correlationId")
    public String getCorrelationId() {
        return correlationId;
    }

    @DynamoDbAttribute("fxContractId")
    @DynamoDbSecondaryPartitionKey(indexNames = "fxContractId-timestamp-index")
    public String getFxContractId() {
        return fxContractId;
    }

    @DynamoDbAttribute("externalIdentifier")
    @DynamoDbSecondaryPartitionKey(indexNames = "externalIdentifier-timestamp-index")
    public String getExternalIdentifier() {
        return externalIdentifier;
    }

    @DynamoDbAttribute("creditOriginDetails")
    public Map<String, String> getCreditOriginDetails() {
        return creditOriginDetails;
    }

    public Map<String, AttributeValue> toAttributeValueMap() {
        Map<String, AttributeValue> map = new HashMap<>();

        map.put("documentId", AttributeValue.fromS(Optional.ofNullable(getDocumentId()).orElse("")));
        map.put("transactionId", AttributeValue.fromS(Optional.ofNullable(getTransactionId()).orElse("")));
        map.put("accountId", AttributeValue.fromS(Optional.ofNullable(getAccountId()).orElse("")));

        map.put("original_amount", AttributeValue.fromN(
                Optional.ofNullable(getOriginalAmount())
                        .map(BigDecimal::toPlainString)
                        .orElse(BigDecimal.ZERO.toPlainString())
        ));
        map.put("received_amount", AttributeValue.fromN(
                Optional.ofNullable(getProcessedAmount())
                        .map(BigDecimal::toPlainString)
                        .orElse(BigDecimal.ZERO.toPlainString())
        ));
        map.put("final_balance", AttributeValue.fromN(
                Optional.ofNullable(getFinalBalance())
                        .map(BigDecimal::toPlainString)
                        .orElse(BigDecimal.ZERO.toPlainString())
        ));

        map.put("description", AttributeValue.fromS(Optional.ofNullable(getDescription()).orElse("")));
        map.put("type", AttributeValue.fromS(Optional.ofNullable(getType()).orElse("")));
        map.put("correlationId", AttributeValue.fromS(Optional.ofNullable(getCorrelationId()).orElse("")));
        map.put("fxContractId", AttributeValue.fromS(Optional.ofNullable(getFxContractId()).orElse("")));
        map.put("externalIdentifier", AttributeValue.fromS(Optional.ofNullable(getExternalIdentifier())
                .orElse("")));

        map.put("timestamp", AttributeValue.fromS(
                Optional.ofNullable(getTimestamp())
                        .map(Instant::toString)
                        .orElse(Instant.EPOCH.toString())
        ));

        if (getCreditOriginDetails() != null && !getCreditOriginDetails().isEmpty()) {
            Map<String, AttributeValue> creditMap = getCreditOriginDetails().entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> AttributeValue.fromS(Optional.ofNullable(e.getValue()).orElse(""))
                    ));
            map.put("creditOriginDetails", AttributeValue.fromM(creditMap));
        }

        return map;
    }

    public static Transaction fromMateraCallback(final MateraCallback callback, final String transactionId,
                                                 final String externalId, final String documentoRemetente,
                                                 final BigDecimal value) {
        return Transaction.builder()
                .transactionId(transactionId)
                .externalIdentifier(externalId)
                .status(callback.getStatus())
                .originalAmount(callback.getOriginalAmount())
                .processedAmount(value)
                .timestamp(Instant.now())
                .accountId(documentoRemetente)
                .build();
    }
}
