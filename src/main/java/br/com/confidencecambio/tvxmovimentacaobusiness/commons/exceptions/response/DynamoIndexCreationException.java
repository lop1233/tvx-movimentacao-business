package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class DynamoIndexCreationException extends RuntimeException {

    public DynamoIndexCreationException(final String message) {
        super(message);
    }

    public DynamoIndexCreationException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
