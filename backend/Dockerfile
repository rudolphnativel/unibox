# syntax=docker/dockerfile:1
# Builds one service image: docker build --build-arg SERVICE=auth-service -t unibox/auth-service backend

FROM maven:3.10.0-eclipse-temurin-27 AS build
ARG SERVICE
# Maven Central answers 429 when many builds start together: retry with back-off.
ENV MAVEN_ARGS="-Daether.connector.http.retryHandler.count=8 -Daether.connector.http.retryHandler.intervalMax=60000"
WORKDIR /workspace
COPY .mvn .mvn
COPY pom.xml .
COPY gateway/pom.xml gateway/
COPY auth-service/pom.xml auth-service/
COPY mail-service/pom.xml mail-service/
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -pl "${SERVICE}" -am dependency:go-offline
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl "${SERVICE}" -am package -DskipTests -Dspotless.check.skip=true -Djacoco.skip=true \
    && cp "${SERVICE}"/target/"${SERVICE}"-*.jar /workspace/app.jar \
    && java -Djarmode=tools -jar /workspace/app.jar extract --layers --launcher --destination /workspace/extracted

FROM eclipse-temurin:21-jre-alpine
RUN apk upgrade --no-cache && addgroup -S -g 10001 unibox && adduser -S -u 10001 -G unibox unibox
WORKDIR /app
COPY --from=build --chown=unibox:unibox /workspace/extracted/dependencies/ ./
COPY --from=build --chown=unibox:unibox /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=unibox:unibox /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=unibox:unibox /workspace/extracted/application/ ./
USER 10001:10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/urandom"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
