FROM gcr.io/distroless/java25-debian13:nonroot

COPY target/doctor-service.jar /app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app.jar"]