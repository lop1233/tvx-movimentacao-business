package br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExceptionsTest {

    private static final String TEST_MESSAGE = "Test error message";
    private static final RuntimeException TEST_CAUSE = new RuntimeException("Test cause");

    @Test
    @DisplayName("ClientOperationException deve ser criada com mensagem")
    void testClientOperationExceptionShouldBeCreatedWithMessage() {
        final var exception = new ClientOperationException(TEST_MESSAGE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasNoCause();
    }

    @Test
    @DisplayName("ClientOperationException deve ser criada com mensagem e causa")
    void testClientOperationExceptionShouldBeCreatedWithMessageAndCause() {
        final var exception = new ClientOperationException(TEST_MESSAGE, TEST_CAUSE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasCause(TEST_CAUSE);
    }

    @Test
    @DisplayName("ClientOperationException deve ser lançada")
    void testClientOperationExceptionShouldBeThrown() {
        assertThatThrownBy(() -> {
            throw new ClientOperationException(TEST_MESSAGE);
        })
                .isInstanceOf(ClientOperationException.class)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE);
    }

    @Test
    @DisplayName("TransactionNotFoundException deve ser criada com mensagem")
    void testTransactionNotFoundExceptionShouldBeCreatedWithMessage() {
        final var exception = new TransactionNotFoundException(TEST_MESSAGE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasNoCause();
    }

    @Test
    @DisplayName("TransactionNotFoundException deve ser criada com mensagem e causa")
    void testTransactionNotFoundExceptionShouldBeCreatedWithMessageAndCause() {
        final var exception = new TransactionNotFoundException(TEST_MESSAGE, TEST_CAUSE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasCause(TEST_CAUSE);
    }

    @Test
    @DisplayName("TransactionNotFoundException deve ser lançada")
    void testTransactionNotFoundExceptionShouldBeThrown() {
        assertThatThrownBy(() -> {
            throw new TransactionNotFoundException(TEST_MESSAGE);
        })
                .isInstanceOf(TransactionNotFoundException.class)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE);
    }

    @Test
    @DisplayName("AccountNotFoundException deve ser criada com mensagem e causa")
    void testAccountNotFoundExceptionShouldBeCreatedWithMessageAndCause() {
        final var exception = new AccountNotFoundException(TEST_MESSAGE, TEST_CAUSE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasCause(TEST_CAUSE);
    }

    @Test
    @DisplayName("AccountNotFoundException deve ser lançada com causa")
    void testAccountNotFoundExceptionShouldBeThrownWithCause() {
        final var originalException = new IllegalStateException("Invalid state");

        assertThatThrownBy(() -> {
            throw new AccountNotFoundException("Account error", originalException);
        })
                .isInstanceOf(AccountNotFoundException.class)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Account error")
                .hasCause(originalException);
    }

    @Test
    @DisplayName("TransactionServiceException deve ser criada com mensagem e causa")
    void testTransactionServiceExceptionShouldBeCreatedWithMessageAndCause() {
        final var exception = new TransactionServiceException(TEST_MESSAGE, TEST_CAUSE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasCause(TEST_CAUSE);
    }

    @Test
    @DisplayName("TransactionServiceException deve ser lançada com causa")
    void testTransactionServiceExceptionShouldBeThrownWithCause() {
        final var originalException = new IllegalArgumentException("Invalid argument");

        assertThatThrownBy(() -> {
            throw new TransactionServiceException("Service error", originalException);
        })
                .isInstanceOf(TransactionServiceException.class)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Service error")
                .hasCause(originalException);
    }

    @Test
    @DisplayName("DynamoDbRepositoryException deve ser criada com mensagem e causa")
    void testDynamoDbRepositoryExceptionShouldBeCreatedWithMessageAndCause() {
        final var exception = new DynamoDbRepositoryException(TEST_MESSAGE, TEST_CAUSE);

        assertThat(exception)
                .isInstanceOf(RuntimeException.class)
                .hasMessage(TEST_MESSAGE)
                .hasCause(TEST_CAUSE);
    }

    @Test
    @DisplayName("DynamoDbRepositoryException deve ser lançada com causa")
    void testDynamoDbRepositoryExceptionShouldBeThrownWithCause() {
        final var originalException = new NullPointerException("Null pointer");

        assertThatThrownBy(() -> {
            throw new DynamoDbRepositoryException("Repository error", originalException);
        })
                .isInstanceOf(DynamoDbRepositoryException.class)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Repository error")
                .hasCause(originalException);
    }

    @Test
    @DisplayName("Todas exceções devem ser RuntimeExceptions")
    void testAllExceptionsShouldBeRuntimeExceptions() {
        final var clientException = new ClientOperationException("test");
        final var transactionNotFoundException = new TransactionNotFoundException("test");
        final var accountNotFoundException = new AccountNotFoundException("test");
        final var transactionServiceException = new TransactionServiceException("test");
        final var dynamoDbException = new DynamoDbRepositoryException("test");

        assertThat(clientException).isInstanceOf(RuntimeException.class);
        assertThat(transactionNotFoundException).isInstanceOf(RuntimeException.class);
        assertThat(accountNotFoundException).isInstanceOf(RuntimeException.class);
        assertThat(transactionServiceException).isInstanceOf(RuntimeException.class);
        assertThat(dynamoDbException).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("Exceções com mensagem nula devem ser tratadas")
    void testExceptionsWithNullMessageShouldBeHandled() {
        final var clientException = new ClientOperationException(null);
        final var transactionNotFoundException = new TransactionNotFoundException(null);
        final var accountNotFoundException = new AccountNotFoundException(null);
        final var transactionServiceException = new TransactionServiceException(null);
        final var dynamoDbException = new DynamoDbRepositoryException(null);

        assertThat(clientException.getMessage()).isNull();
        assertThat(transactionNotFoundException.getMessage()).isNull();
        assertThat(accountNotFoundException.getMessage()).isNull();
        assertThat(transactionServiceException.getMessage()).isNull();
        assertThat(dynamoDbException.getMessage()).isNull();
    }

    @Test
    @DisplayName("Exceções com causa nula devem ser tratadas")
    void testExceptionsWithNullCauseShouldBeHandled() {
        final var clientException = new ClientOperationException(TEST_MESSAGE, null);
        final var transactionNotFoundException = new TransactionNotFoundException(TEST_MESSAGE, null);
        final var accountNotFoundException = new AccountNotFoundException(TEST_MESSAGE, null);
        final var transactionServiceException = new TransactionServiceException(TEST_MESSAGE, null);
        final var dynamoDbException = new DynamoDbRepositoryException(TEST_MESSAGE, null);

        assertThat(clientException.getCause()).isNull();
        assertThat(transactionNotFoundException.getCause()).isNull();
        assertThat(accountNotFoundException.getCause()).isNull();
        assertThat(transactionServiceException.getCause()).isNull();
        assertThat(dynamoDbException.getCause()).isNull();
    }
}
