package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class ExternalEventRuntimeException extends RuntimeException {
    public ExternalEventRuntimeException(final String message) {
        super(message);
    }

    public ExternalEventRuntimeException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
