package br.com.confidencecambio.tvxmovimentacaobusiness.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetricsTestController {

    private static final long SLEEP_DURATION_MS = 500L;

    private final Counter customCounter;
    private final Timer customTimer;

    @Autowired
    private CustomMetrics customMetrics;

    public MetricsTestController(final MeterRegistry meterRegistry) {
        this.customCounter = meterRegistry.counter("custom.test.counter", "type", "validation");
        this.customTimer = meterRegistry.timer("custom.test.timer", "type", "processing");
    }

    @GetMapping("/metrics/counter/test")
    public String generateCustomMetrics() {
        customCounter.increment();

        customTimer.record(() -> {
            try {
                Thread.sleep(SLEEP_DURATION_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        return "Custom metrics registered!";
    }

    @GetMapping("/metrics/test")
    public String testMetrics() {
        customMetrics.incrementRecebidos();
        customMetrics.incrementProcessados();
        customMetrics.incrementErro();
        return "CustomMetrics incremented!";
    }
}
