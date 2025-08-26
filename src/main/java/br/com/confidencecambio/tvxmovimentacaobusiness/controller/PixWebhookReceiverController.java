package br.com.confidencecambio.tvxmovimentacaobusiness.controller;

import br.com.confidencecambio.tvxmovimentacaobusiness.domain.ValidationResult;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.webhook.MateraCallback;
import br.com.confidencecambio.tvxmovimentacaobusiness.metrics.CustomMetrics;
import br.com.confidencecambio.tvxmovimentacaobusiness.service.processing.EventProcessingService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/webhook/receiver/pix")
@Slf4j
public class PixWebhookReceiverController {

    private static final String METRIC_NAME = "pix_webhook_processing_duration";

    private final EventProcessingService eventProcessingService;
    private final PixWebhookValidator pixWebhookValidator;
    private final CustomMetrics customMetrics;
    private final MeterRegistry safeMeterRegistry;

    public PixWebhookReceiverController(final EventProcessingService eventProcessingService,
                                        final PixWebhookValidator pixWebhookValidator,
                                        final CustomMetrics customMetrics,
                                        final MeterRegistry meterRegistry) {
        this.eventProcessingService = Objects.requireNonNull(eventProcessingService);
        this.pixWebhookValidator = Objects.requireNonNull(pixWebhookValidator);
        this.customMetrics = Objects.requireNonNull(customMetrics);
        this.safeMeterRegistry = Objects.requireNonNull(meterRegistry, "meterRegistry is required");
    }

    @PostMapping
    public ResponseEntity<Void> receiver(@RequestBody final MateraCallback callback) {
        long startTime = System.nanoTime();

        customMetrics.incrementRecebidos();

        ValidationResult validation = pixWebhookValidator.validateCallback(callback);

        if (!validation.isValid()) {
            log.warn("Callback ignorado - {}", validation.getMessage());
            customMetrics.incrementErro();
            recordTimer(METRIC_NAME, "rejected", startTime);
            return ResponseEntity.ok().build();
        }

        log.debug("Callback aceito. Tipo={}, Documento={}, ManagementAccountId={}, PoolAccountId={}, TxId={}",
                validation.getTipo(), validation.getDocumento(), validation.getManagementAccountId(),
                validation.getPoolAccountId(), callback.getTransactionId());

        try {
            eventProcessingService.processWebhookCashIn(callback);
            customMetrics.incrementProcessados();
        } catch (RuntimeException ex) {
            log.error("Erro ao processar callback", ex);
            customMetrics.incrementErro();
            recordTimer(METRIC_NAME, "error", startTime);
            return ResponseEntity.internalServerError().build();
        }

        recordTimer(METRIC_NAME, "accepted", startTime);
        return ResponseEntity.accepted().build();
    }

    private void recordTimer(final String name, final String status, final long startTime) {
        long duration = System.nanoTime() - startTime;
        Timer.builder(name)
                .description("Tempo de processamento dos callbacks PIX")
                .tag("status", status)
                .register(safeMeterRegistry)
                .record(duration, TimeUnit.NANOSECONDS);
    }
}

