package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.factory;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    // ===== Defaults =====

    private static TaxIdentifier defaultTaxIdentifier() {
        return TaxIdentifier.builder()
                .taxId("12345678900")
                .country("Brasil")
                .taxIdMasked("*********")
                .build();
    }

    private static InstantPaymentParticipant defaultInstantPaymentParticipant() {
        return InstantPaymentParticipant.builder()
                .name("John Doe")
                .taxIdentifier(defaultTaxIdentifier())
                .build();
    }

    private static ExternalEvents.RecipientAccount defaultRecipientAccount() {
        return ExternalEvents.RecipientAccount.builder()
                .accountId("acc789")
                .build();
    }

    // ===== Account helpers (split pequeno por método) =====

    private static ManagementAccountClients.ManagementAccountClientsBuilder baseAccount(final String id) {
        return ManagementAccountClients.builder().documentId(id);
    }

    private static ManagementAccountClients.ManagementAccountClientsBuilder withContactDefaults(
            final ManagementAccountClients.ManagementAccountClientsBuilder b) {
        return b.email("cliente@exemplo.com")
                .phone("+55 11 99999-9999");
    }

    private static ManagementAccountClients.ManagementAccountClientsBuilder withProfileDefaults(
            final ManagementAccountClients.ManagementAccountClientsBuilder b) {
        return b.clientName("Cliente Exemplo")
                .status("ATIVO")
                .clientType("PF");
    }

    private static ManagementAccountClients.ManagementAccountClientsBuilder withBalance(
            final ManagementAccountClients.ManagementAccountClientsBuilder b,
            final BigDecimal balance) {
        return b.balance(balance);
    }

    private static ManagementAccountClients.ManagementAccountClientsBuilder withTimestampsNow(
            final ManagementAccountClients.ManagementAccountClientsBuilder b) {
        final Instant now = Instant.now();
        return b.createdAt(now).updatedAt(now);
    }

    public static ManagementAccountClients account(final String id, final BigDecimal balance) {
        return withTimestampsNow(
                withBalance(
                        withProfileDefaults(
                                withContactDefaults(
                                        baseAccount(id)
                                )
                        ),
                        balance
                )
        ).build();
    }

    // ===== Transaction helpers (split pequeno por método) =====

    private static Transaction.TransactionBuilder baseTx(final String documentId,
                                                         final String transactionId,
                                                         final String accountId,
                                                         final String externalIdentifier,
                                                         final Instant timestamp) {
        return Transaction.builder()
                .documentId(documentId)
                .transactionId(transactionId)
                .accountId(accountId)
                .externalIdentifier(externalIdentifier)
                .timestamp(timestamp);
    }

    private static Transaction.TransactionBuilder withAmounts(final Transaction.TransactionBuilder b,
                                                              final BigDecimal original,
                                                              final BigDecimal processed) {
        return b.originalAmount(original).processedAmount(processed);
    }

    private static Transaction.TransactionBuilder withMeta(final Transaction.TransactionBuilder b,
                                                           final String type,
                                                           final String status,
                                                           final String description,
                                                           final BigDecimal finalBalance) {
        return b.type(type)
                .status(status)
                .description(description)
                .finalBalance(finalBalance);
    }

    private static Transaction.TransactionBuilder withCorrelations(final Transaction.TransactionBuilder b,
                                                                   final String transactionId) {
        final String corr = "corr-" + transactionId;
        final String fx = "fx-" + transactionId;
        return b.creditOriginDetails(Map.of())
                .correlationId(corr)
                .fxContractId(fx);
    }

    public static Transaction creditTx(final String documentId,
                                       final String transactionId,
                                       final String accountId,
                                       final String externalIdentifier,
                                       final BigDecimal amount,
                                       final Instant timestamp) {
        return creditTx(
                documentId, transactionId, accountId, externalIdentifier, amount, timestamp, amount,
                "Transação crédito default");
    }

    public static Transaction creditTx(final String documentId,
                                       final String transactionId,
                                       final String accountId,
                                       final String externalIdentifier,
                                       final BigDecimal amount,
                                       final Instant timestamp,
                                       final BigDecimal finalBalance,
                                       final String description) {
        return withCorrelations(
                withMeta(
                        withAmounts(
                                baseTx(documentId, transactionId, accountId, externalIdentifier, timestamp),
                                amount, amount
                        ),
                        "CREDIT", "COMPLETED", description, finalBalance
                ),
                transactionId
        ).build();
    }

    public static Transaction debitTx(final String documentId,
                                      final String transactionId,
                                      final String accountId,
                                      final String externalIdentifier,
                                      final BigDecimal amount,
                                      final Instant timestamp) {
        return debitTx(
                documentId, transactionId, accountId, externalIdentifier, amount, timestamp, amount,
                "Transação débito default");
    }

    public static Transaction debitTx(final String documentId,
                                      final String transactionId,
                                      final String accountId,
                                      final String externalIdentifier,
                                      final BigDecimal amount,
                                      final Instant timestamp,
                                      final BigDecimal finalBalance,
                                      final String description) {
        return withCorrelations(
                withMeta(
                        withAmounts(
                                baseTx(documentId, transactionId, accountId, externalIdentifier, timestamp),
                                amount, amount
                        ),
                        "DEBIT", "PENDING", description, finalBalance
                ),
                transactionId
        ).build();
    }

    public static Transaction tx(final String documentId,
                                 final String transactionId,
                                 final String accountId,
                                 final String externalIdentifier,
                                 final BigDecimal originalAmount,
                                 final BigDecimal processedAmount,
                                 final String type,
                                 final String status,
                                 final String description,
                                 final BigDecimal finalBalance,
                                 final Instant timestamp) {
        return withCorrelations(
                withMeta(
                        withAmounts(
                                baseTx(documentId, transactionId, accountId, externalIdentifier, timestamp),
                                originalAmount, processedAmount
                        ),
                        type, status, description, finalBalance
                ),
                transactionId
        ).build();
    }

    // ===== ExternalEvents / InstantPayment =====

    public static ExternalEvents externalEvent(final String id,
                                               final String transactionId,
                                               final String externalIdentifier,
                                               final Instant timestamp) {
        return ExternalEvents.builder()
                .id(id)
                .transactionId(transactionId)
                .originalAmount(new BigDecimal("100.00"))
                .receivedAmount(new BigDecimal("98.00"))
                .externalIdentifier(externalIdentifier)
                .recipientAccount(defaultRecipientAccount())
                .financialStatement(Map.of("status", "OK"))
                .status("COMPLETED")
                .callbackType("PAYMENT")
                .instantPayment(instantPaymentDefault())
                .mediator("PIX")
                .version("1.0")
                .timestamp(timestamp)
                .build();
    }

    public static InstantPaymentTransaction instantPaymentDefault() {
        return InstantPaymentTransaction.builder()
                .sender(defaultInstantPaymentParticipant())
                .endToEndId("e2e-001")
                .build();
    }
}
