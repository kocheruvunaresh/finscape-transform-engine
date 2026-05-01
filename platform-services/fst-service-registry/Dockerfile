FROM eclipse-temurin:21-jdk-alpine
VOLUME /tmp
COPY target/fst-service-registry-*.jar app.jar
EXPOSE 8094
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8094/actuator/health || exit 1
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser
ENTRYPOINT ["java", "-jar", "/app.jar"]
