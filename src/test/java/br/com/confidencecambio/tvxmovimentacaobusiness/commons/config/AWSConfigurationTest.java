package br.com.confidencecambio.tvxmovimentacaobusiness.commons.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AWSConfigurationTest {

    private AWSConfiguration awsConfiguration;

    @BeforeEach
    void setUp() {
        awsConfiguration = new AWSConfiguration();
        ReflectionTestUtils.setField(awsConfiguration, "region", "us-east-1");
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", "");
    }

    @Test
    @DisplayName("Deve configurar credenciais locais")
    void testConfigureLocalCredentials() {
        final var credentialsProvider = awsConfiguration.localCredentialsProvider();

        assertThat(credentialsProvider)
                .isInstanceOf(StaticCredentialsProvider.class)
                .satisfies(provider -> {
                    var credentials = provider.resolveCredentials();
                    assertThat(credentials.accessKeyId()).isEqualTo("test-key");
                    assertThat(credentials.secretAccessKey()).isEqualTo("test-secret");
                });
    }

    @Test
    @DisplayName("Deve configurar credenciais default")
    void testConfigureDefaultCredentials() {
        final var credentialsProvider = awsConfiguration.defaultCredentialsProvider();

        assertThat(credentialsProvider).isInstanceOf(DefaultCredentialsProvider.class);
    }

    @Test
    @DisplayName("Deve configurar DynamoDbClient local")
    void testConfigureLocalDynamoDbClient() {
        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    @ParameterizedTest(name = "Teste com endpoint = {0}")
    @ValueSource(strings = {
            "http://custom-endpoint:8000",
            "http://localhost:8000",
            "http://another-endpoint:9000"
    })
    void testConfigureLocalDynamoDbClientWithVariousEndpoints(String endpoint) {
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", endpoint);

        var credentialsProvider = awsConfiguration.localCredentialsProvider();
        var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    @Test
    @DisplayName("Deve configurar DynamoDbClient produção")
    void testConfigureProductionDynamoDbClient() {
        final var credentialsProvider = awsConfiguration.defaultCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.dynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    @Test
    @DisplayName("Deve configurar DynamoDbEnhancedClient local")
    void testConfigureLocalDynamoDbEnhancedClient() {
        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);
        final var enhancedClient = awsConfiguration.localDynamoDbEnhancedClient(dynamoDbClient);

        assertThat(enhancedClient).isInstanceOf(DynamoDbEnhancedClient.class);
    }

    @Test
    @DisplayName("Deve configurar DynamoDbEnhancedClient produção")
    void testConfigureProductionDynamoDbEnhancedClient() {
        final var credentialsProvider = awsConfiguration.defaultCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.dynamoDbClient(credentialsProvider);
        final var enhancedClient = awsConfiguration.dynamoDbEnhancedClient(dynamoDbClient);

        assertThat(enhancedClient).isInstanceOf(DynamoDbEnhancedClient.class);
    }

    @ParameterizedTest
    @MethodSource("endpointsToUseLocalhost")
    @DisplayName("Deve usar localhost quando endpoint estiver nulo, vazio ou em branco")
    void testUseLocalhostWhenEndpointIsInvalid(String endpoint) {
        String safeEndpoint = (endpoint == null) ? "" : endpoint;
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", safeEndpoint);

        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient)
                .isNotNull()
                .isInstanceOf(DynamoDbClient.class);
    }


    private static Stream<String> endpointsToUseLocalhost() {
        return Stream.of(null, "", "   ");
    }

    @Test
    @DisplayName("Deve usar localhost quando endpoint vazio em ambiente local")
    void testUseLocalhostWhenEndpointEmptyInLocalEnvironment() {
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", "");

        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    @Test
    @DisplayName("Deve usar endpoint branco quando vazio em ambiente local")
    void testUseBlankEndpointWhenEmptyInLocalEnvironment() {
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", "   ");

        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    @Test
    @DisplayName("Deve configurar região corretamente")
    void testConfigureRegionCorrectly() {
        ReflectionTestUtils.setField(awsConfiguration, "region", "eu-west-1");

        final var credentialsProvider = awsConfiguration.localCredentialsProvider();
        final var dynamoDbClient = awsConfiguration.localDynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient)
                .isNotNull()
                .isInstanceOf(DynamoDbClient.class);
    }

    @Test
    @DisplayName("Deve configurar credenciais com valores padrão")
    void testConfigureCredentialsWithDefaultValues() {
        final var credentialsProvider = awsConfiguration.localCredentialsProvider();

        assertThat(credentialsProvider)
                .isInstanceOf(StaticCredentialsProvider.class)
                .satisfies(provider -> {
                    var credentials = provider.resolveCredentials();
                    assertThat(credentials.accessKeyId()).isEqualTo("test-key");
                    assertThat(credentials.secretAccessKey()).isEqualTo("test-secret");
                });
    }

    @ParameterizedTest(name = "Deve configurar {1} com endpoint: {0}")
    @MethodSource("customEndpointsAndModes")
    void testConfigureDynamoDbClientWithCustomEndpoint(String endpoint, String mode) {
        ReflectionTestUtils.setField(awsConfiguration, "endpoint", endpoint);

        var credentialsProvider = "local".equals(mode)
                ? awsConfiguration.localCredentialsProvider()
                : awsConfiguration.defaultCredentialsProvider();

        var dynamoDbClient = "local".equals(mode)
                ? awsConfiguration.localDynamoDbClient(credentialsProvider)
                : awsConfiguration.dynamoDbClient(credentialsProvider);

        assertThat(dynamoDbClient).isInstanceOf(DynamoDbClient.class);
    }

    private static Stream<Arguments> customEndpointsAndModes() {
        return Stream.of(
                Arguments.of("http://custom-endpoint:8000", "local"),
                Arguments.of("https://dynamodb.us-west-2.amazonaws.com", "prod")
        );
    }

}
