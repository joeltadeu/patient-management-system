FROM eclipse-temurin:25-jre-alpine

ADD target/discovery-service.jar discovery-service.jar

EXPOSE 8761

RUN adduser -D pms
USER pms

ENTRYPOINT ["java", "-jar", "/discovery-service.jar"]
