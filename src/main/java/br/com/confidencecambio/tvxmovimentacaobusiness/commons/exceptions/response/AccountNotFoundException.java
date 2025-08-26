package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

/**
 * Exception thrown when an account referenced in a transaction cannot be found.
 */
public class AccountNotFoundException extends RuntimeException {


    public AccountNotFoundException(final String message) {
        super(message);
    }

    public AccountNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
