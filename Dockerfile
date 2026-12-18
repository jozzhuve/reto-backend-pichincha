# syntax=docker/dockerfile:1
# Una sola etapa Maven genera los dos JAR; las imágenes finales no contienen fuentes ni Maven.
FROM maven:3.9.12-eclipse-temurin-21 AS backend-build
WORKDIR /workspace

COPY pom.xml ./
COPY common/pom.xml common/pom.xml
COPY experience-api/pom.xml experience-api/pom.xml
COPY support-api/pom.xml support-api/pom.xml
COPY acceptance-tests/pom.xml acceptance-tests/pom.xml
COPY common/src common/src
COPY experience-api/src experience-api/src
COPY support-api/src support-api/src
COPY acceptance-tests/src acceptance-tests/src
COPY config config

# package ejecuta las pruebas de la configuración Maven normal; release y load son gates independientes.
RUN mvn -B package

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S -g 10001 app && adduser -S -D -H -u 10001 -G app app \
    && mkdir -p /app /data /app/keys \
    && touch /app/keys/.keep && chown -R app:app /app /data \
    && chmod 700 /app/keys
WORKDIR /app
COPY --chown=10001:10001 scripts/start_container.sh /app/start_container.sh
USER 10001:10001
ENV APP_BIND_ADDRESS=0.0.0.0
ENTRYPOINT ["java", "-jar", "/app/application.jar"]

FROM runtime AS support
COPY --from=backend-build --chown=10001:10001 /workspace/support-api/target/support-api-1.0.0-SNAPSHOT-exec.jar /app/application.jar
EXPOSE 8082

FROM runtime AS experience
COPY --from=backend-build --chown=10001:10001 /workspace/experience-api/target/experience-api-1.0.0-SNAPSHOT-exec.jar /app/application.jar
EXPOSE 8081
