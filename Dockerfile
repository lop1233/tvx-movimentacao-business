FROM azul/zulu-openjdk-alpine:21-jre

ARG OTEL_VERSION=2.17.0

# Diretório para o agent
RUN mkdir -p /otel

# Baixa o agent do OpenTelemetry com verificação
RUN apk add --no-cache curl && \
    curl -sSL -o /otel/opentelemetry-javaagent.jar \
    https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${OTEL_VERSION}/opentelemetry-javaagent.jar && \
    test -s /otel/opentelemetry-javaagent.jar

VOLUME /tmp

ARG JAR_FILE
COPY ${JAR_FILE} /app.jar
COPY entrypoint.sh /entrypoint.sh

# Instala certificados e dependências
RUN apk update && apk upgrade && \
    apk add --no-cache ca-certificates libc6-compat && \
    update-ca-certificates && \
    chmod +x /entrypoint.sh && \
    rm -rf /var/cache/apk/*

ENTRYPOINT ["/entrypoint.sh"]
