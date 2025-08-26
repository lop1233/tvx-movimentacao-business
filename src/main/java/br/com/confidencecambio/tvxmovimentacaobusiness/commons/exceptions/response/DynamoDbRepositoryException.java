package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

public class DynamoDbRepositoryException extends RuntimeException {
    public DynamoDbRepositoryException(final String message) {
        super(message);
    }

    public DynamoDbRepositoryException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
