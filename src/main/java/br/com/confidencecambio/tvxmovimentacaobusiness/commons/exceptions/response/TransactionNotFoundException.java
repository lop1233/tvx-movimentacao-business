package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

/**
 * Exception thrown when a transaction cannot be found.
 */
public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(final String message) {
        super(message);
    }

    public TransactionNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
