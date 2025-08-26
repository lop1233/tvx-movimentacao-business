package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

/**
 * Identificador fiscal com copy constructor.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@DynamoDbBean
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaxIdentifier {
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String taxId;
    private String country;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String taxIdMasked;

    public TaxIdentifier(final TaxIdentifier other) {
        this.taxId = other.getTaxId();
        this.country = other.getCountry();
        this.taxIdMasked = other.getTaxIdMasked();
    }
}
