package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import br.com.confidencecambio.tvxmovimentacaobusiness.commons.exceptions.response.DynamoDbRepositoryException;
import br.com.confidencecambio.tvxmovimentacaobusiness.domain.entity.ManagementAccountClients;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.ScanEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GenericDynamoDbServiceTest {

    private DynamoDbClient lowLevel;
    private DynamoDbTable<ManagementAccountClients> table;
    private GenericDynamoDbService<ManagementAccountClients> service;

    @BeforeEach
    void setup() {
        DynamoDbEnhancedClient enhancedClient = mock(DynamoDbEnhancedClient.class);
        lowLevel = mock(DynamoDbClient.class);
        table = mock(DynamoDbTable.class);

        when(enhancedClient.table(anyString(), any(TableSchema.class))).thenReturn(table);

        service = new GenericDynamoDbService<>(enhancedClient, lowLevel, ManagementAccountClients.class, "AccountTable");
    }

    @Test
    @DisplayName("Deve salvar conta delegando para tabela")
    void testShouldSaveAccountDelegatingToTable() {
        final var account = new ManagementAccountClients();
        service.save(account);
        verify(table).putItem(account);
    }

    @Test
    @DisplayName("Deve buscar conta por ID retornando valor")
    void testShouldFindAccountByIdReturningValue() {
        final var account = new ManagementAccountClients();
        when(table.getItem(any(Consumer.class))).thenReturn(account);
        assertThat(service.findById("id")).isSameAs(account);
    }

    @Test
    @DisplayName("Deve buscar todas contas retornando items")
    void testShouldFindAllAccountsReturningItems() {
        final var account = new ManagementAccountClients();
        final var pages = mock(PageIterable.class);
        final SdkIterable<ManagementAccountClients> items = () -> List.of(account).iterator();
        when(pages.items()).thenReturn(items);
        when(table.scan()).thenReturn(pages);
        assertThat(service.findAll()).containsExactly(account);
    }

    @Test
    @DisplayName("Deve deletar conta por ID delegando para tabela")
    void testShouldDeleteAccountByIdDelegatingToTable() {
        service.deleteById("id");
        verify(table).deleteItem(any(Consumer.class));
    }

    @Test
    @DisplayName("Deve buscar conta usando expressão filtro")
    void testShouldFindAccountUsingFilterExpression() {
        final var account = new ManagementAccountClients();
        final var pages = mock(PageIterable.class);
        final SdkIterable<ManagementAccountClients> items = () -> List.of(account).iterator();
        when(pages.items()).thenReturn(items);
        when(table.scan(any(ScanEnhancedRequest.class))).thenReturn(pages);
        final var expression = Expression.builder().expression("ownerName = :v").build();
        assertThat(service.findBy(expression)).containsExactly(account);
    }

    @Test
    @DisplayName("Deve executar escrita transacional delegando para nível baixo")
    void testShouldExecuteTransactionalWriteDelegatingToLowLevel() {
        service.transactWrite(builder -> builder.transactItems(
                TransactWriteItem.builder().put(Put.builder().tableName("t").item(Map.of()).build()).build()
        ));
        verify(lowLevel).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando ocorrer erro DynamoDB")
    void testShouldThrowExceptionWhenDynamoDbErrorOccurs() {
        doThrow(DynamoDbException.builder().message("Erro no DynamoDB").build())
                .when(table).putItem(any(ManagementAccountClients.class));

        ThrowableAssert.ThrowingCallable callable = () -> service.save(new ManagementAccountClients());

        assertThatThrownBy(callable)
                .isInstanceOf(DynamoDbRepositoryException.class)
                .hasMessageContaining("Erro no DynamoDB");
    }

}
