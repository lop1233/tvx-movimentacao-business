package br.com.confidencecambio.tvxmovimentacaobusiness.controller;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.ValidationResult;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import java.util.function.Consumer;

public final class ValidationContext {

    private final MateraCallback callback;
    private String type;
    private String document;
    private String managementAccountId;
    private String poolAccountId;

    public ValidationContext(final MateraCallback callback) {
        this.callback = deepCopy(callback);
    }

    public MateraCallback getCallback() {
        return deepCopy(this.callback);
    }

    public String getType() { return type; }
    public String getDocument() { return document; }
    public String getManagementAccountId() { return managementAccountId; }
    public String getPoolAccountId() { return poolAccountId; }

    public void updateFrom(final ValidationResult result) {
        setIfNotNull(result.getTipo(), (String v) -> this.type = v);
        setIfNotNull(result.getDocumento(), (String v) -> this.document = v);
        setIfNotNull(result.getManagementAccountId(), (String v) -> this.managementAccountId = v);
        setIfNotNull(result.getPoolAccountId(), (String v) -> this.poolAccountId = v);
    }

    private static <T> void setIfNotNull(final T value, final Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }

    // ===== Defensive copy helpers =====

    private static MateraCallback deepCopy(final MateraCallback source) {
        if (source == null) {
            return null;
        }
        return MateraCallback.builder()
                .callbackType(source.getCallbackType())
                .instantPayment(copy(source.getInstantPayment()))
                .recipientAccount(copy(source.getRecipientAccount()))
                .originalAmount(source.getOriginalAmount())
                .receivedAmount(source.getReceivedAmount())
                .transactionId(source.getTransactionId())
                .externalIdentifier(source.getExternalIdentifier())
                .status(source.getStatus())
                .mediator(source.getMediator())
                .version(source.getVersion())
                .managementAccountId(source.getManagementAccountId())
                .build();
    }

    private static InstantPaymentTransaction copy(final InstantPaymentTransaction source) {
        if (source == null) {
            return null;
        }
        return InstantPaymentTransaction.builder()
                .sender(copy(source.getSender()))
                .build();
    }

    private static InstantPaymentParticipant copy(final InstantPaymentParticipant source) {
        if (source == null) {
            return null;
        }
        return InstantPaymentParticipant.builder()
                .taxIdentifier(copy(source.getTaxIdentifier()))
                .build();
    }

    private static TaxIdentifier copy(final TaxIdentifier source) {
        if (source == null) {
            return null;
        }
        return TaxIdentifier.builder()
                .taxId(source.getTaxId())
                .build();
    }

    private static ExternalEvents.RecipientAccount copy(final ExternalEvents.RecipientAccount source) {
        if (source == null) {
            return null;
        }
        return ExternalEvents.RecipientAccount.builder()
                .accountId(source.getAccountId())
                .build();
    }
}
