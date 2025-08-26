package br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;


import java.math.BigDecimal;
import java.util.function.UnaryOperator;

@Getter
@Setter
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class MateraCallback {

    private final BigDecimal originalAmount;
    private final BigDecimal receivedAmount;
    private final String transactionId;
    private final String externalIdentifier;
    private final String callbackType;
    private final String status;
    private final String mediator;
    private final String version;
    private final String managementAccountId;

    private ExternalEvents.RecipientAccount recipientAccount;
    private InstantPaymentTransaction instantPayment;

    public ExternalEvents.RecipientAccount getRecipientAccount() {
        return nullSafeCopy(recipientAccount, ra -> ExternalEvents.RecipientAccount.builder()
                .accountId(ra.getAccountId())
                .build());
    }

    public void setRecipientAccount(final ExternalEvents.RecipientAccount recipientAccount) {
        this.recipientAccount = nullSafeCopy(recipientAccount, ra -> ExternalEvents.RecipientAccount.builder()
                .accountId(ra.getAccountId())
                .build());
    }

    public InstantPaymentTransaction getInstantPayment() {
        return nullSafeCopy(instantPayment, ipt -> InstantPaymentTransaction.builder()
                .sender(ipt.getSender())
                .recipient(ipt.getRecipient())
                .endToEndId(ipt.getEndToEndId())
                .legacyReconciliationIdentifier(ipt.getLegacyReconciliationIdentifier())
                .additionalInformation(ipt.getAdditionalInformation())
                .build());
    }

    public void setInstantPayment(final InstantPaymentTransaction instantPayment) {
        this.instantPayment = nullSafeCopy(instantPayment, ipt -> InstantPaymentTransaction.builder()
                .sender(ipt.getSender())
                .recipient(ipt.getRecipient())
                .endToEndId(ipt.getEndToEndId())
                .legacyReconciliationIdentifier(ipt.getLegacyReconciliationIdentifier())
                .additionalInformation(ipt.getAdditionalInformation())
                .build());
    }

    private static <T> T nullSafeCopy(final T value, final UnaryOperator<T> copier) {
        return value == null ? null : copier.apply(value);
    }

    // Builder customizado para cópias defensivas
    public static class MateraCallbackBuilder {

        public MateraCallbackBuilder recipientAccount(final ExternalEvents.RecipientAccount recipientAccount) {
            this.recipientAccount = nullSafeCopy(recipientAccount, ra -> ExternalEvents.RecipientAccount.builder()
                    .accountId(ra.getAccountId())
                    .build());
            return this;
        }

        public MateraCallbackBuilder instantPayment(final InstantPaymentTransaction instantPayment) {
            this.instantPayment = nullSafeCopy(instantPayment, ipt -> InstantPaymentTransaction.builder()
                    .sender(ipt.getSender())
                    .recipient(ipt.getRecipient())
                    .endToEndId(ipt.getEndToEndId())
                    .legacyReconciliationIdentifier(ipt.getLegacyReconciliationIdentifier())
                    .additionalInformation(ipt.getAdditionalInformation())
                    .build());
            return this;
        }
    }
}
