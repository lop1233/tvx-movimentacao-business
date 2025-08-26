package br.com.confidencecambio.tvxmovimentacaobusiness.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

import java.util.function.UnaryOperator;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder(toBuilder = true)
@DynamoDbBean
@NoArgsConstructor
public class InstantPaymentTransaction {

    private InstantPaymentParticipant sender;
    private InstantPaymentParticipant recipient;
    private String endToEndId;
    private String legacyReconciliationIdentifier;
    private String additionalInformation;

    // Construtor manual com cópia defensiva
    public InstantPaymentTransaction(final InstantPaymentParticipant sender,
                                     final InstantPaymentParticipant recipient,
                                     final String endToEndId,
                                     final String legacyReconciliationIdentifier,
                                     final String additionalInformation) {
        this.sender = nullSafeCopy(sender, InstantPaymentParticipant::new);
        this.recipient = nullSafeCopy(recipient, InstantPaymentParticipant::new);
        this.endToEndId = endToEndId;
        this.legacyReconciliationIdentifier = legacyReconciliationIdentifier;
        this.additionalInformation = additionalInformation;
    }

    public InstantPaymentParticipant getSender() {
        return nullSafeCopy(sender, InstantPaymentParticipant::new);
    }

    public void setSender(final InstantPaymentParticipant sender) {
        this.sender = nullSafeCopy(sender, InstantPaymentParticipant::new);
    }

    public InstantPaymentParticipant getRecipient() {
        return nullSafeCopy(recipient, InstantPaymentParticipant::new);
    }

    public void setRecipient(final InstantPaymentParticipant recipient) {
        this.recipient = nullSafeCopy(recipient, InstantPaymentParticipant::new);
    }

    private static <T> T nullSafeCopy(final T value, final UnaryOperator<T> copier) {
        return value == null ? null : copier.apply(value);
    }

    // Inner class sempre depois de todos os métodos
    public static class InstantPaymentTransactionBuilder {
        public InstantPaymentTransactionBuilder sender(final InstantPaymentParticipant sender) {
            this.sender = nullSafeCopy(sender, InstantPaymentParticipant::new);
            return this;
        }

        public InstantPaymentTransactionBuilder recipient(final InstantPaymentParticipant recipient) {
            this.recipient = nullSafeCopy(recipient, InstantPaymentParticipant::new);
            return this;
        }
    }
}
