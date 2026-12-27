FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/patient-service.jar /app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app.jar"]
