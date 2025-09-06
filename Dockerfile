FROM openjdk:17-jdk-slim

WORKDIR /app

# Copy the jar file
COPY target/teams-echo-bot-1.0.0.jar app.jar

# Expose the port
EXPOSE 3978

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD curl -f http://localhost:3978/api/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]