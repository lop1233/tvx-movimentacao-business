package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Data;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

import java.util.Objects;

/**
 * Provedor de serviços de pagamento com copy constructor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@DynamoDbBean
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class PaymentServiceProvider {
    private String name;
    private String ispb;

    public PaymentServiceProvider(final PaymentServiceProvider other) {
        Objects.requireNonNull(other, "other must not be null");
        this.name = other.getName();
        this.ispb = other.getIspb();
    }
}
