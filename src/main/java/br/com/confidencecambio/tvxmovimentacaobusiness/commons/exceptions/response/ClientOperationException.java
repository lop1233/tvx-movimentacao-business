package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class ClientOperationException extends RuntimeException {
    public ClientOperationException(final String message) {
        super(message);
    }

    public ClientOperationException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
