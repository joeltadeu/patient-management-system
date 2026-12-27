FROM eclipse-temurin:25-jre-alpine

ADD target/config-server.jar app.jar

EXPOSE 8888

RUN adduser -D pms
USER pms

ENTRYPOINT ["java", "-jar", "/app.jar"]
