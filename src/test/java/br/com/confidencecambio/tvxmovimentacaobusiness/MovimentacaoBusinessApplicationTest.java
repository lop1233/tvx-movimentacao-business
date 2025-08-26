package br.com.confidencecambio.tvxmovimentacaobusiness;

import br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb.ServiceIntegrationBaseToDynamodbTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;


@ActiveProfiles({"test", "local"})
class MovimentacaoBusinessApplicationTest extends ServiceIntegrationBaseToDynamodbTest {

    @Test
    @DisplayName("O contexto da aplicação deve carregar")
    void testApplicationContextLoadsSuccessfully() {

        assertThat(System.getProperty("user.dir")).isNotEmpty();
    }
}
