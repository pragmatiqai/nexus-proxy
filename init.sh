#!/bin/bash

# Nexus Proxy Initialization Script
# This script sets up the development environment for the AI Proxy application

set -e

echo "========================================="
echo "Nexus Proxy - Initialization Script"
echo "========================================="

# Check if Java 21 is installed
echo "Checking Java version..."
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -ge 21 ]; then
        echo "✓ Java $JAVA_VERSION detected"
    else
        echo "✗ Java 21 or higher required. Current version: $JAVA_VERSION"
        exit 1
    fi
else
    echo "✗ Java not found. Please install Java 21 or higher"
    exit 1
fi

# Check if Maven is available
echo "Checking Maven..."
if command -v mvn &> /dev/null; then
    echo "✓ Maven detected"
else
    echo "✓ Using Maven wrapper (./mvnw)"
fi

# Check if Docker is running
echo "Checking Docker..."
if command -v docker &> /dev/null && docker info &> /dev/null; then
    echo "✓ Docker is running"
else
    echo "⚠ Docker not running. Required for Elasticsearch and Kibana"
fi

# Create necessary directories
echo "Creating directories..."
mkdir -p logs
echo "✓ Directories created"

# Build the project
echo "Building project..."
./mvnw clean package -DskipTests
echo "✓ Build completed"

# Start Elasticsearch and Kibana
echo "Starting Elasticsearch and Kibana..."
cd env/local
docker-compose up -d elasticsearch kibana
cd ../..

echo "Waiting for Elasticsearch to be ready..."
for i in {1..30}; do
    if curl -s http://localhost:9200/_cluster/health &> /dev/null; then
        echo "✓ Elasticsearch is ready"
        break
    fi
    if [ $i -eq 30 ]; then
        echo "✗ Elasticsearch failed to start"
        exit 1
    fi
    sleep 2
done

echo ""
echo "========================================="
echo "Initialization completed successfully!"
echo "========================================="
echo ""
echo "Next steps:"
echo "1. Run the application: ./mvnw spring-boot:run"
echo "2. Configure your browser/system to use proxy: localhost:8081"
echo "3. Import certificate 'littleproxy-mitm.pem' to your browser/system"
echo "4. Access Kibana: http://localhost:5601"
echo "5. Elasticsearch: http://localhost:9200"
echo ""
echo "For more information, see README.md"
echo ""
