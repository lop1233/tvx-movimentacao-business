package br.com.confidencecambio.tvxmovimentacaobusiness.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CustomMetrics {

    private static final String METRICS_NAME = "pix_webhook_eventos";
    private static final String STATUS = "status";
    private static final String RECEBIDO = "recebido";
    private static final String PROCESSADO = "processado";
    private static final String ERRO = "erro";

    private final Counter eventosRecebidosCounter;
    private final Counter eventosProcessadosCounter;
    private final Counter eventosComErroCounter;

    @Autowired
    public CustomMetrics(final MeterRegistry meterRegistry) {
        this.eventosRecebidosCounter = Counter.builder(METRICS_NAME)
                .description("Total de eventos recebidos do webhook PIX")
                .tag(STATUS, RECEBIDO)
                .register(meterRegistry);

        this.eventosProcessadosCounter = Counter.builder(METRICS_NAME)
                .description("Total de eventos processados com sucesso")
                .tag(STATUS, PROCESSADO)
                .register(meterRegistry);

        this.eventosComErroCounter = Counter.builder(METRICS_NAME)
                .description("Total de eventos que falharam no processamento")
                .tag(STATUS, ERRO)
                .register(meterRegistry);
    }

    public void incrementRecebidos() {
        eventosRecebidosCounter.increment();
    }

    public void incrementProcessados() {
        eventosProcessadosCounter.increment();
    }

    public void incrementErro() {
        eventosComErroCounter.increment();
    }
}
