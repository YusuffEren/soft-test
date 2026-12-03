# syntax=docker/dockerfile:1
# Multi-stage build for the soft-test help desk (IT-22). Tests run in CI (GitHub Actions); the image build only packages.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Strip CR in case the build context comes from an older Windows checkout with CRLF endings (DEF-04).
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw --batch-mode --quiet dependency:go-offline
COPY src/ src/
RUN ./mvnw --batch-mode --quiet package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 helpdesk
WORKDIR /app
COPY --from=build /workspace/target/soft-test-*.jar app.jar
USER helpdesk
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
