# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy parent and module POMs first to cache dependency resolution
COPY pom.xml .
COPY ticketflow-common ticketflow-common
COPY services/config-server/pom.xml services/config-server/pom.xml
COPY services/discovery-server/pom.xml services/discovery-server/pom.xml
COPY services/api-gateway/pom.xml services/api-gateway/pom.xml
COPY services/customer-service/pom.xml services/customer-service/pom.xml
COPY services/event-service/pom.xml services/event-service/pom.xml
COPY services/booking-service/pom.xml services/booking-service/pom.xml
COPY services/ticket-service/pom.xml services/ticket-service/pom.xml
COPY services/payment-service/pom.xml services/payment-service/pom.xml
COPY services/notification-service/pom.xml services/notification-service/pom.xml
COPY services/ai-assistant-service/pom.xml services/ai-assistant-service/pom.xml

# Copy source code and package the target service
COPY services services
ARG SERVICE_NAME
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl services/${SERVICE_NAME} -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
ARG SERVICE_NAME
COPY --from=build /workspace/services/${SERVICE_NAME}/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]