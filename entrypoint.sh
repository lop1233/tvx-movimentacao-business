#!/bin/sh

source /etc/profile
export TZ=America/Sao_Paulo

exec java \
  -javaagent:/otel/opentelemetry-javaagent.jar \
  -Duser.timezone=America/Sao_Paulo \
  -Djava.security.egd=file:/dev/./urandom \
  -jar /app.jar
