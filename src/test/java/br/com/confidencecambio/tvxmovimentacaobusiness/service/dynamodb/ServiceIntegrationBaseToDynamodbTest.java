package br.com.confidencecambio.tvxmovimentacaobusiness.service.dynamodb;

import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.aws.secretsmanager.enabled=false",
        "spring.config.import=",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8080",
        "local.jwt.token.validation.skippable=true",
        "KAFKA_SASL_USERNAME=test",
        "KAFKA_SASL_PASSWORD=test",
        "OAUTH_CLIENT_REGISTRATION_ID=test",
        "OAUTH_CLIENT_PRINCIPAL_NAME=test",
        "OAUTH_CLIENT_ID=test",
        "OAUTH_CLIENT_SECRET=test",
        "OAUTH_CLIENT_AUTHORIZATION_GRANT_TYPE=client_credentials",
        "OAUTH_CLIENT_TOKEN_URI=http://localhost/oauth/token",
        "OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4317",
        "OTEL_EXPORTER_OTLP_HEADERS_AUTHORIZATION=test",
        "PUSH_NOTIFICATION_TOPIC_ARN=arn:aws:sns:sa-east-1:000000000000:test-topic",
        "dynamodb.tables.management-account-clients=ManagementAccountClientsTable",
        "dynamodb.tables.management-account-clients=tvx-management-account-clients-test",
        "dynamodb.tables.transaction=tvx-transaction-test",
        "dynamodb.tables.external-events=tvx-external-events-test",
        "dynamodb.tables.webhook-raw-event=tvx-webhook-raw-event-test"
})
@ActiveProfiles({"test", "local"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnableAutoConfiguration(exclude = {
        io.opentelemetry.instrumentation.spring.autoconfigure.OpenTelemetryAutoConfiguration.class
})
public abstract class ServiceIntegrationBaseToDynamodbTest {
}
