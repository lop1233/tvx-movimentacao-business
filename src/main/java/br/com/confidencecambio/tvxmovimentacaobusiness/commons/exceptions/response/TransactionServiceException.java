package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class TransactionServiceException extends RuntimeException {
    public TransactionServiceException(final String message) {
        super(message);
    }

    public TransactionServiceException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
