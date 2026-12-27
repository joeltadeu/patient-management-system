FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/appointment-service.jar /app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "/app.jar"]