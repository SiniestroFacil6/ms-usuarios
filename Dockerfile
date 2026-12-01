# syntax=docker/dockerfile:1

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src ./src
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jdk AS layers
WORKDIR /layers
COPY --from=build /app/target/ms-usuarios.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:21-jre
WORKDIR /app

LABEL org.opencontainers.image.title="ms-usuarios" \
      org.opencontainers.image.description="SiniestroFacil - usuarios, roles y emision de JWT" \
      org.opencontainers.image.version="2.0.0" \
      org.opencontainers.image.source="https://github.com/SiniestroFacil6/ms-usuarios"

RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring

COPY --from=layers --chown=spring:spring /layers/extracted/dependencies/ ./
COPY --from=layers --chown=spring:spring /layers/extracted/spring-boot-loader/ ./
COPY --from=layers --chown=spring:spring /layers/extracted/snapshot-dependencies/ ./
COPY --from=layers --chown=spring:spring /layers/extracted/application/ ./

USER spring

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError" \
    DB_PORT=3306

EXPOSE 8082

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=3 \
  CMD ["bash", "-c", "</dev/tcp/127.0.0.1/8082"]

ENTRYPOINT ["java", "-jar", "application.jar"]
