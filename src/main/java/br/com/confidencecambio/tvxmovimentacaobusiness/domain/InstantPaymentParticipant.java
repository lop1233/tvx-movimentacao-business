package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

import java.util.function.UnaryOperator;

@JsonIgnoreProperties(ignoreUnknown = true)
@DynamoDbBean
@NoArgsConstructor
@Builder(toBuilder = true)
@ToString
@EqualsAndHashCode
public class InstantPaymentParticipant {

    // 1. Campos
    private String name;
    private String alias;
    private TaxIdentifier taxIdentifier;
    private PaymentServiceProvider paymentServiceProvider;
    private InstantPaymentAccount account;

    // 2. Construtores
    public InstantPaymentParticipant(final InstantPaymentParticipant other) {
        if (other != null) {
            this.name = other.getName();
            this.alias = other.getAlias();
            this.taxIdentifier = other.getTaxIdentifier();
            this.paymentServiceProvider = other.getPaymentServiceProvider();
            this.account = other.getAccount();
        }
    }

    public InstantPaymentParticipant(final String name,
                                     final String alias,
                                     final TaxIdentifier taxIdentifier,
                                     final PaymentServiceProvider paymentServiceProvider,
                                     final InstantPaymentAccount account) {
        this.name = name;
        this.alias = alias;
        this.taxIdentifier = nullSafeCopy(taxIdentifier, TaxIdentifier::new);
        this.paymentServiceProvider = nullSafeCopy(paymentServiceProvider, PaymentServiceProvider::new);
        this.account = nullSafeCopy(account, InstantPaymentAccount::new);
    }

    // 3. Getters
    public String getName() {
        return name;
    }

    public String getAlias() {
        return alias;
    }

    public TaxIdentifier getTaxIdentifier() {
        return nullSafeCopy(taxIdentifier, TaxIdentifier::new);
    }

    public PaymentServiceProvider getPaymentServiceProvider() {
        return nullSafeCopy(paymentServiceProvider, PaymentServiceProvider::new);
    }

    public InstantPaymentAccount getAccount() {
        return nullSafeCopy(account, InstantPaymentAccount::new);
    }

    // 4. Setters
    public void setName(final String name) {
        this.name = name;
    }

    public void setAlias(final String alias) {
        this.alias = alias;
    }

    public void setTaxIdentifier(final TaxIdentifier taxIdentifier) {
        this.taxIdentifier = nullSafeCopy(taxIdentifier, TaxIdentifier::new);
    }

    public void setPaymentServiceProvider(final PaymentServiceProvider paymentServiceProvider) {
        this.paymentServiceProvider = nullSafeCopy(paymentServiceProvider, PaymentServiceProvider::new);
    }

    public void setAccount(final InstantPaymentAccount account) {
        this.account = nullSafeCopy(account, InstantPaymentAccount::new);
    }

    // 5. Métodos utilitários
    private static <T> T nullSafeCopy(final T value, final UnaryOperator<T> copier) {
        return value == null ? null : copier.apply(value);
    }

    // 6. Classe interna após tudo
    public static class InstantPaymentParticipantBuilder {

        public InstantPaymentParticipantBuilder taxIdentifier(final TaxIdentifier value) {
            this.taxIdentifier = nullSafeCopy(value, TaxIdentifier::new);
            return this;
        }

        public InstantPaymentParticipantBuilder paymentServiceProvider(final PaymentServiceProvider value) {
            this.paymentServiceProvider = nullSafeCopy(value, PaymentServiceProvider::new);
            return this;
        }

        public InstantPaymentParticipantBuilder account(final InstantPaymentAccount value) {
            this.account = nullSafeCopy(value, InstantPaymentAccount::new);
            return this;
        }
    }
}

