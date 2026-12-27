FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/auth-service.jar /app.jar

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "/app.jar"]