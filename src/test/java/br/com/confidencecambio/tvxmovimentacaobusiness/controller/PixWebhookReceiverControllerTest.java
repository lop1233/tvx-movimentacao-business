package br.com.confidencecambio.tvxmovimentacaobusiness.controller;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.ValidationResult;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import br.com.confidencecambio.tvxmovimentacaobusiness.metrics.CustomMetrics;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.processing.EventProcessingService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.ResponseEntity;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PixWebhookReceiverControllerTest {

    private EventProcessingService eventProcessingService;
    private PixWebhookValidator pixWebhookValidator;
    private PixWebhookReceiverController controller;

    @BeforeEach
    void setUp() {
        eventProcessingService = mock(EventProcessingService.class);
        pixWebhookValidator = mock(PixWebhookValidator.class);
        CustomMetrics customMetrics = mock(CustomMetrics.class);
        MeterRegistry meterRegistry = new SimpleMeterRegistry();

        controller = new PixWebhookReceiverController(
                eventProcessingService,
                pixWebhookValidator,
                customMetrics,
                meterRegistry
        );
    }

    static Stream<String> mensagensErroInvalidas() {
        return Stream.of(
                "instantPayment ausente",
                "CPF/CNPJ do remetente ausente",
                "managementAccountId ausente",
                "PoolAccountId do destinatário ausente"
        );
    }

    @ParameterizedTest
    @MethodSource("mensagensErroInvalidas")
    @DisplayName("Deve Ignorar Callback quando inválido (parametrizado)")
    void testDeveIgnorarCallbackQuandoInvalido(String mensagemErro) {
        MateraCallback callback = mock(MateraCallback.class);
        when(pixWebhookValidator.validateCallback(callback))
                .thenReturn(ValidationResult.invalid(mensagemErro));
        ResponseEntity<Void> response = controller.receiver(callback);
        assertEquals(ResponseEntity.ok().build(), response);
        verifyNoInteractions(eventProcessingService);
    }

    @Test
    @DisplayName("Deve Ignorar Callback quando tipo não aceito")
    void testDeveIgnorarCallbackQuandoTipoNaoAceito() {
        MateraCallback callback = mock(MateraCallback.class);
        when(pixWebhookValidator.validateCallback(callback))
                .thenReturn(ValidationResult.invalid("tipo não aceito: OUTRO_TIPO"));
        ResponseEntity<Void> response = controller.receiver(callback);
        assertEquals(ResponseEntity.ok().build(), response);
        verifyNoInteractions(eventProcessingService);
    }

    @Test
    @DisplayName("Deve Aceitar Callback quando dados válidos")
    void testDeveAceitarCallbackQuandoDadosValidos() {
        MateraCallback callback = mock(MateraCallback.class);
        String tipo = PixWebhookValidator.DEPOSIT_INSTANT_PAYMENT;
        String documento = "12345678901";
        String managementAccountId = "MAN123";
        String poolAccountId = "ACC123";
        String transactionId = "123e4567-e89b-12d3-a456-426614174000";
        when(callback.getTransactionId()).thenReturn(transactionId);
        when(pixWebhookValidator.validateCallback(callback))
                .thenReturn(ValidationResult.valid(tipo, documento, managementAccountId, poolAccountId));
        ResponseEntity<Void> response = controller.receiver(callback);

        assertEquals(ResponseEntity.accepted().build(), response);
        verify(eventProcessingService).processWebhookCashIn(callback);
    }
}
