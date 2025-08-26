package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class TransactionMappingException extends RuntimeException {
    public TransactionMappingException(final String message) {
        super(message);
    }

    public TransactionMappingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
