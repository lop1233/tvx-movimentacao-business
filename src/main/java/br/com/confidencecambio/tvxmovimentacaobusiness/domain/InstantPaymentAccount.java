package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Data;
import lombok.ToString;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

/**
 * Conta do participante com copy constructor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@DynamoDbBean
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class InstantPaymentAccount {

    @ToString.Exclude
    private String accountNumber;
    private String branch;
    private String bank;

    public InstantPaymentAccount(final InstantPaymentAccount other) {
        this.accountNumber = other.getAccountNumber();
        this.branch = other.getBranch();
        this.bank = other.getBank();
    }
}
