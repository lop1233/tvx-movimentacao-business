package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class WebhookCallbackProcessingException extends RuntimeException {

    public WebhookCallbackProcessingException(final String message) {
        super(message);
    }

    public WebhookCallbackProcessingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
