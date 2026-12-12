ARG OVERWRITE_VERSION

# Maven repository to build with: empty by default; CI replaces it with the
# restored GitHub Actions cache via --build-context maven_repository=<dir>.
FROM scratch AS maven_repository

### Stage 1: build UI
# Keep this identical to .nvmrc (a FROM line cannot read a file).
FROM node:22 AS BUILD_UI_STAGE

WORKDIR /agr_curation
COPY src/main/cliapp ./cliapp

WORKDIR /agr_curation/cliapp
RUN make all build

### Stage 2: build API (and include UI components)
FROM maven:3.9-sapmachine-21 as BUILD_API_STAGE
ARG OVERWRITE_VERSION

# copy the src code to the container
COPY ./ ./
# Use default properties file
COPY ./src/main/resources/application.properties.defaults ./src/main/resources/application.properties
# copy the UI build artifacts to the container
COPY --from=BUILD_UI_STAGE /agr_curation/cliapp/build/index.html  ./src/main/resources/META-INF/resources/index.html
COPY --from=BUILD_UI_STAGE /agr_curation/cliapp/build/favicon.ico ./src/main/resources/META-INF/resources/favicon.ico
COPY --from=BUILD_UI_STAGE /agr_curation/cliapp/build/assets/ ./src/main/resources/META-INF/resources/assets/
COPY --from=BUILD_UI_STAGE /agr_curation/cliapp/build/static/ ./src/main/resources/META-INF/resources/static/

# Optionally overwrite the application version stored in the pom.xml
RUN --mount=type=bind,from=maven_repository,target=/root/.m2/repository,rw \
    if [ "${OVERWRITE_VERSION}" != "" ]; then \
        mvn versions:set -ntp -DnewVersion=$OVERWRITE_VERSION; \
    fi;
# build the api jar
RUN --mount=type=bind,from=maven_repository,target=/root/.m2/repository,rw \
    mvn -T 8 clean package -Dquarkus.package.type=uber-jar -ntp

### Stage 3: build final application image
FROM eclipse-temurin:21-jre-alpine

WORKDIR /agr_curation

# copy only the artifacts we need from the first stage and discard the rest
COPY --from=BUILD_API_STAGE /target/agr_curation_api-runner.jar .

# Expose necessary ports
EXPOSE 8080

# Set default env variables for local docker application execution
ENV QUARKUS_DATASOURCE_JDBC_URL jdbc:postgresql://postgres:5432/curation
ENV QUARKUS_DATASOURCE_USERNAME postgres
ENV QUARKUS_DATASOURCE_PASSWORD postgres

ENV QUARKUS_HIBERNATE_SEARCH_ORM_ELASTICSEARCH_HOSTS opensearch:9200
ENV QUARKUS_HIBERNATE_SEARCH_ORM_ELASTICSEARCH_PROTOCOL http

# Start the application
CMD ["java", "-XX:InitialRAMPercentage=50", "-XX:MaxRAMPercentage=90", "-jar", "agr_curation_api-runner.jar"]
