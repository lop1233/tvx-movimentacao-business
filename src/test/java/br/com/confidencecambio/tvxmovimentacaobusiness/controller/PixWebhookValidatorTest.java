package br.com.confidencecambio.tvxmovimentacaobusiness.controller;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.ValidationResult;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static br.com.confidencecambio.tvxmovimentacaobusiness.controller.PixWebhookValidator.DEPOSIT_INSTANT_PAYMENT;
import static br.com.confidencecambio.tvxmovimentacaobusiness.controller.PixWebhookValidator.PAYMENT_INSTANT_PAYMENT;
import static org.junit.jupiter.api.Assertions.*;

class PixWebhookValidatorTest {

    private PixWebhookValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PixWebhookValidator();
    }

    private MateraCallback buildMinimalValidCallback(final String type, final String taxId,
                                                     final String managementAccountId, final String poolAccountId) {
        TaxIdentifier senderTaxId = TaxIdentifier.builder()
                .taxId(taxId)
                .build();

        InstantPaymentParticipant sender = InstantPaymentParticipant.builder()
                .taxIdentifier(senderTaxId)
                .build();

        InstantPaymentTransaction instantPayment = InstantPaymentTransaction.builder()
                .sender(sender)
                .build();

        ExternalEvents.RecipientAccount recipientAccount = ExternalEvents.RecipientAccount.builder()
                .accountId(poolAccountId)
                .build();

        return MateraCallback.builder()
                .callbackType(type)
                .instantPayment(instantPayment)
                .recipientAccount(recipientAccount)
                .managementAccountId(managementAccountId)
                // Para não deixar campos finais nulos, setamos valores padrão mínimos para os outros campos:
                .originalAmount(null)
                .receivedAmount(null)
                .transactionId(null)
                .externalIdentifier(null)
                .status(null)
                .mediator(null)
                .version(null)
                .build();
    }

    @Test
    @DisplayName("Should fail when callbackType is null")
    void testShouldFailWhenCallbackTypeIsNull() {
        MateraCallback callback = buildMinimalValidCallback(null, "12345678901", "MAN-1",
                "POOL-1");        // callbackType já está null, não precisa resetar

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("CallbackType não pode ser nulo", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when callbackType is not accepted")
    void testShouldFailWhenCallbackTypeIsNotAccepted() {
        MateraCallback callback = buildMinimalValidCallback("SOMETHING_ELSE", "12345678901",
                "MAN-1", "POOL-1");

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("tipo não aceito: SOMETHING_ELSE", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when instantPayment is missing")
    void testShouldFailWhenInstantPaymentIsMissing() {
        MateraCallback callback = buildMinimalValidCallback(DEPOSIT_INSTANT_PAYMENT, "12345678901",
                "MAN-1", "POOL-1");

        // Cria um callback novo, igual ao anterior, mas instantPayment null (não tem setter, então recria)
        callback = MateraCallback.builder()
                .callbackType(callback.getCallbackType())
                .instantPayment(null)
                .recipientAccount(callback.getRecipientAccount())
                .originalAmount(callback.getOriginalAmount())
                .receivedAmount(callback.getReceivedAmount())
                .transactionId(callback.getTransactionId())
                .externalIdentifier(callback.getExternalIdentifier())
                .status(callback.getStatus())
                .mediator(callback.getMediator())
                .version(callback.getVersion())
                .managementAccountId(callback.getManagementAccountId())
                .build();

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("instantPayment ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when sender is null (missing document)")
    void testShouldFailWhenSenderIsNull() {
        // Construindo instantPayment sem sender
        InstantPaymentTransaction instantPaymentWithoutSender = InstantPaymentTransaction.builder()
                .sender(null)
                .build();

        MateraCallback callback = MateraCallback.builder()
                .callbackType(PAYMENT_INSTANT_PAYMENT)
                .instantPayment(instantPaymentWithoutSender)
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("ACC-1")
                        .build())
                .originalAmount(null)
                .receivedAmount(null)
                .transactionId(null)
                .externalIdentifier(null)
                .status(null)
                .mediator(null)
                .version(null)
                .managementAccountId("MAN-1")
                .build();

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("CPF/CNPJ do remetente ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when taxIdentifier is null (missing document)")
    void testShouldFailWhenTaxIdentifierIsNull() {
        // sender sem taxIdentifier
        InstantPaymentParticipant senderWithoutTaxId = InstantPaymentParticipant.builder()
                .taxIdentifier(null)
                .build();

        InstantPaymentTransaction instantPayment = InstantPaymentTransaction.builder()
                .sender(senderWithoutTaxId)
                .build();

        MateraCallback callback = MateraCallback.builder()
                .callbackType(DEPOSIT_INSTANT_PAYMENT)
                .instantPayment(instantPayment)
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("ACC-1")
                        .build())
                .originalAmount(null)
                .receivedAmount(null)
                .transactionId(null)
                .externalIdentifier(null)
                .status(null)
                .mediator(null)
                .version(null)
                .managementAccountId("MAN-1")
                .build();

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("CPF/CNPJ do remetente ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when sender document is blank")
    void testShouldFailWhenSenderDocumentIsBlank() {
        // taxId com espaços em branco
        MateraCallback callback = buildMinimalValidCallback(PAYMENT_INSTANT_PAYMENT, "   ", "MAN-1", "POOL-1");

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("CPF/CNPJ do remetente ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when managementAccountId is null")
    void testShouldFailWhenManagementAccountIdIsNull() {
        MateraCallback callback = buildMinimalValidCallback(DEPOSIT_INSTANT_PAYMENT, "12345678901", null, "POOL-1");

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("managementAccountId ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when managementAccountId is blank")
    void testShouldFailWhenManagementAccountIdIsBlank() {
        MateraCallback callback = buildMinimalValidCallback(PAYMENT_INSTANT_PAYMENT, "12345678901", "   ", "POOL-1");

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("managementAccountId ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should fail when accountId is blank")
    void testShouldFailWhenAccountIdIsBlank() {
        MateraCallback callback = buildMinimalValidCallback(PAYMENT_INSTANT_PAYMENT, "12345678901", "MAN-1", "   ");

        ValidationResult result = validator.validateCallback(callback);

        assertFalse(result.isValid());
        assertEquals("PoolAccountId do destinatário ausente", result.getMessage());
    }

    @Test
    @DisplayName("Should validate successfully for DEPOSIT_INSTANT_PAYMENT")
    void testShouldValidateSuccessfullyForDeposit() {
        String taxId = "12345678901";
        String managementAccountId = "MAN-1";
        String poolAccountId = "POOL-1";
        MateraCallback callback = buildMinimalValidCallback(DEPOSIT_INSTANT_PAYMENT, taxId, managementAccountId, poolAccountId);

        ValidationResult result = validator.validateCallback(callback);

        assertTrue(result.isValid());
        assertEquals(DEPOSIT_INSTANT_PAYMENT, result.getTipo());
        assertEquals(taxId, result.getDocumento());
        assertEquals(managementAccountId, result.getManagementAccountId());
        assertEquals(poolAccountId, result.getPoolAccountId());
    }

    @Test
    @DisplayName("Should validate successfully for PAYMENT_INSTANT_PAYMENT")
    void testShouldValidateSuccessfullyForPayment() {
        String taxId = "44556677889900";
        String managementAccountId = "MAN-XYZ";
        String poolAccountId = "ACC-XYZ";
        MateraCallback callback = buildMinimalValidCallback(PAYMENT_INSTANT_PAYMENT, taxId, managementAccountId, poolAccountId);

        ValidationResult result = validator.validateCallback(callback);

        assertTrue(result.isValid());
        assertEquals(PAYMENT_INSTANT_PAYMENT, result.getTipo());
        assertEquals(taxId, result.getDocumento());
        assertEquals(managementAccountId, result.getManagementAccountId());
        assertEquals(poolAccountId, result.getPoolAccountId());
    }
}
