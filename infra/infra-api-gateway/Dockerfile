FROM eclipse-temurin:25-jre-alpine

ADD target/api-gateway-service.jar app.jar

EXPOSE 9094

RUN adduser -D pms
USER pms

ENTRYPOINT ["java", "-jar", "/app.jar"]
