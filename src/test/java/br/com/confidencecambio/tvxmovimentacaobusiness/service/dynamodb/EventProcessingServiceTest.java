package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.WebhookCallbackProcessingException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentParticipant;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.InstantPaymentTransaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.TaxIdentifier;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ExternalEvents;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.Transaction;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.processing.EventProcessingService;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.processing.WebhookRawEventService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

class EventProcessingServiceTest {

    private WebhookRawEventService rawEventService;
    private ExternalEventsService externalEventService;
    private TransactionService transactionService;
    private EventProcessingService service;

    @BeforeEach
    public void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        rawEventService = mock(WebhookRawEventService.class);
        externalEventService = mock(ExternalEventsService.class);
        transactionService = mock(TransactionService.class);
        service = new EventProcessingService(objectMapper, rawEventService, externalEventService, transactionService);
    }

    @Test
    void testShouldIgnoreIfCallbackIsNull() {
        assertDoesNotThrow(() -> service.processWebhookCashIn(null));
    }

    @Test
    void testShouldProcessValidCallback() {
        MateraCallback callback = MateraCallback.builder()
                .transactionId("tx1")
                .callbackType("CASHIN")
                .originalAmount(BigDecimal.TEN)
                .receivedAmount(BigDecimal.TEN)
                .externalIdentifier("ext1")
                .status("CONFIRMED")
                .mediator("API")
                .version("1.0")
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("acc-1")
                        .build())
                .build();

        service.processWebhookCashIn(callback);
        verify(rawEventService).saveRaw(eq("tx1"), eq("CASHIN"), anyString());
    }

    @Test
    void testShouldThrowOnRawEventError() {
        MateraCallback callback = MateraCallback.builder()
                .transactionId("tx1")
                .callbackType("CASHIN")
                .originalAmount(BigDecimal.TEN)
                .receivedAmount(BigDecimal.TEN)
                .externalIdentifier("ext1")
                .status("CONFIRMED")
                .mediator("API")
                .version("1.0")
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("acc-1")
                        .build())
                .build();
        doThrow(new WebhookCallbackProcessingException("Erro ao salvar evento webhook completo"))
                .when(rawEventService).saveRaw(any(), any(), any());

        assertThrows(WebhookCallbackProcessingException.class, () -> {
            service.processWebhookCashIn(callback);
        });
    }

    @Test
    void testShouldSaveExternalEventAndTransactionSuccessfully() {
        TaxIdentifier taxId = TaxIdentifier.builder()
                .taxId("12345678900")
                .build();

        InstantPaymentParticipant sender = InstantPaymentParticipant.builder()
                .taxIdentifier(taxId)
                .build();

        InstantPaymentTransaction ipt = InstantPaymentTransaction.builder()
                .sender(sender)
                .build();

        MateraCallback callback = MateraCallback.builder()
                .callbackType("CASHIN")
                .transactionId("tx123")
                .externalIdentifier("ext123")
                .status("CONFIRMED")
                .originalAmount(BigDecimal.TEN)
                .receivedAmount(BigDecimal.TEN)
                .mediator("API")
                .version("1")
                .instantPayment(ipt)
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("acc123-pool1")
                        .build())
                .build();

        service.processWebhookCashIn(callback);

        ArgumentCaptor<ExternalEvents> eventCaptor = ArgumentCaptor.forClass(ExternalEvents.class);
        verify(externalEventService, times(1)).save(eventCaptor.capture());
        Assertions.assertEquals("ext123", eventCaptor.getValue().getExternalIdentifier());

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionService, times(1)).save(txCaptor.capture());
        Assertions.assertEquals("tx123", txCaptor.getValue().getTransactionId());
        Assertions.assertEquals("acc123", txCaptor.getValue().getAccountId());
        Assertions.assertEquals(BigDecimal.TEN, txCaptor.getValue().getProcessedAmount());
    }

    @Test
    void testShouldThrowWhenSaveExternalEventFails() {
        TaxIdentifier taxId = TaxIdentifier.builder()
                .taxId("12345678900")
                .build();

        InstantPaymentParticipant sender = InstantPaymentParticipant.builder()
                .taxIdentifier(taxId)
                .build();

        InstantPaymentTransaction ipt = InstantPaymentTransaction.builder()
                .sender(sender)
                .build();

        MateraCallback callback = MateraCallback.builder()
                .callbackType("CASHIN")
                .transactionId("tx123")
                .externalIdentifier("ext123")
                .status("CONFIRMED")
                .originalAmount(BigDecimal.TEN)
                .receivedAmount(BigDecimal.TEN)
                .mediator("API")
                .version("1")
                .instantPayment(ipt)
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("acc123-pool1")
                        .build())
                .build();

        doThrow(DynamoDbException.builder().message("fail").build()).when(externalEventService).save(any());

        assertThrows(WebhookCallbackProcessingException.class, () -> {
            service.processWebhookCashIn(callback);
        });
    }

    @Test
    void testShouldNotPersistWhenAccountIdInvalid() {
        TaxIdentifier taxId = TaxIdentifier.builder()
                .taxId("12345678900")
                .build();

        InstantPaymentParticipant sender = InstantPaymentParticipant.builder()
                .taxIdentifier(taxId)
                .build();

        InstantPaymentTransaction ipt = InstantPaymentTransaction.builder()
                .sender(sender)
                .build();

        MateraCallback callback = MateraCallback.builder()
                .callbackType("CASHIN")
                .transactionId("tx123")
                .externalIdentifier("ext123")
                .status("CONFIRMED")
                .originalAmount(BigDecimal.TEN)
                .receivedAmount(BigDecimal.TEN)
                .mediator("API")
                .version("1")
                .instantPayment(ipt)
                .recipientAccount(ExternalEvents.RecipientAccount.builder()
                        .accountId("invalid")
                        .build())
                .build();

        service.processWebhookCashIn(callback);

        verify(externalEventService, never()).save(any());
        verify(transactionService, never()).save(any());
    }
}