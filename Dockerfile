FROM eclipse-temurin:21-jre-noble

# Set working directory
WORKDIR /app

# Copy the built JAR from GitLab CI artifacts
COPY target/ai-proxy.jar app.jar
# Copy certificates
COPY littleproxy-mitm.p12 .
COPY littleproxy-mitm.pem .

# Optional: expose port if it's a web service
EXPOSE 8081

# Run the application
CMD ["java", "-jar", "app.jar", "--spring.profiles.active=${SPRING_PROFILE}"]
