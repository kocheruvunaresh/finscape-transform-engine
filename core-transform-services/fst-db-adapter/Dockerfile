FROM eclipse-temurin:21-jdk-alpine
VOLUME /tmp
COPY target/fst-db-adapter-*.jar app.jar
EXPOSE 8095
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8095/dbadapter/actuator/health || exit 1
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser
ENTRYPOINT ["java", "-jar", "/app.jar"]
