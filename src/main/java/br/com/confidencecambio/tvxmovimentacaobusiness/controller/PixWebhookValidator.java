package br.com.confidencecambio.tvxmovimentacaobusiness.controller;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.ValidationResult;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Component
public class PixWebhookValidator {

    public static final String DEPOSIT_INSTANT_PAYMENT = "DEPOSIT_INSTANT_PAYMENT";
    public static final String PAYMENT_INSTANT_PAYMENT = "PAYMENT_INSTANT_PAYMENT";

    private static final String MESSAGE_NULL_CALLBACK_TYPE = "CallbackType não pode ser nulo";
    private static final String MESSAGE_TYPE_NOT_ACCEPTED = "tipo não aceito: ";
    private static final String MESSAGE_INSTANT_PAYMENT_MISSING = "instantPayment ausente";
    private static final String MESSAGE_SENDER_DOCUMENT_MISSING = "CPF/CNPJ do remetente ausente";
    private static final String MESSAGE_MANAGEMENT_ACCOUNT_ID_MISSING = "managementAccountId ausente";
    private static final String MESSAGE_POOL_ACCOUNT_ID_MISSING = "PoolAccountId do destinatário ausente";
    private static final String MESSAGE_CALLBACK_NULL = "Callback não pode ser nulo";

    public ValidationResult validateCallback(final MateraCallback callback) {
        ValidationContext context = new ValidationContext(callback);
        List<Function<ValidationContext, ValidationResult>> steps = List.of(
                PixWebhookValidator::validateCallbackIsNotNull,
                PixWebhookValidator::validateType,
                PixWebhookValidator::validateInstantPaymentPresent,
                PixWebhookValidator::validateSenderDocumentPresent,
                PixWebhookValidator::validateManagementAccountId,
                PixWebhookValidator::validatePoolAccountIdPresent
        );
        ValidationResult result = ValidationResult.validTipo(null);
        for (Function<ValidationContext, ValidationResult> step : steps) {
            result = step.apply(context);
            if (!result.isValid()) {
                break;
            }
            context.updateFrom(result);
        }
        return result;
    }

    private static ValidationResult validateCallbackIsNotNull(final ValidationContext context) {
        return context.getCallback() == null
                ? ValidationResult.invalid(MESSAGE_CALLBACK_NULL)
                : ValidationResult.validTipo(null);
    }

    private static ValidationResult validateType(final ValidationContext context) {
        String type = context.getCallback().getCallbackType();
        return switch (type) {
            case null -> ValidationResult.invalid(MESSAGE_NULL_CALLBACK_TYPE);
            case DEPOSIT_INSTANT_PAYMENT, PAYMENT_INSTANT_PAYMENT -> ValidationResult.validTipo(type);
            default -> ValidationResult.invalid(MESSAGE_TYPE_NOT_ACCEPTED + type);
        };
    }

    private static ValidationResult validateInstantPaymentPresent(final ValidationContext context) {
        return context.getCallback().getInstantPayment() == null
                ? ValidationResult.invalid(MESSAGE_INSTANT_PAYMENT_MISSING)
                : ValidationResult.validTipo(context.getType());
    }

    private static ValidationResult validateSenderDocumentPresent(final ValidationContext context) {
        String document = extractSenderDocument(context.getCallback());
        return (document == null || document.isBlank())
                ? ValidationResult.invalid(MESSAGE_SENDER_DOCUMENT_MISSING)
                : ValidationResult.validTipoDocumento(context.getType(), document);
    }

    private static ValidationResult validateManagementAccountId(final ValidationContext context) {
        String managementAccountId = String.valueOf(context.getCallback().getInstantPayment().getSender());
        return (managementAccountId == null || managementAccountId.isBlank())
                ? ValidationResult.invalid(MESSAGE_MANAGEMENT_ACCOUNT_ID_MISSING)
                : ValidationResult.validTipoDocumentoManagementAccount(
                context.getType(), context.getDocument(), managementAccountId
        );
    }

    private static ValidationResult validatePoolAccountIdPresent(final ValidationContext context) {
        String poolAccountId = extractPoolAccountId(context.getCallback());
        return (poolAccountId == null || poolAccountId.isBlank())
                ? ValidationResult.invalid(MESSAGE_POOL_ACCOUNT_ID_MISSING)
                : ValidationResult.valid(
                context.getType(), context.getDocument(), context.getManagementAccountId(), poolAccountId
        );
    }

    private static String extractSenderDocument(final MateraCallback callback) {
        return Optional.ofNullable(callback.getInstantPayment())
                .map(InstantPaymentTransaction::getSender)
                .map(InstantPaymentParticipant::getTaxIdentifier)
                .map(TaxIdentifier::getTaxId)
                .orElse(null);
    }

    private static String extractPoolAccountId(final MateraCallback callback) {
        return Optional.ofNullable(callback.getRecipientAccount())
                .map(ExternalEvents.RecipientAccount::getAccountId)
                .orElse(null);
    }
}
