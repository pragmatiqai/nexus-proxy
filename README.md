# Nexus Proxy

An intelligent MITM (Man-in-the-Middle) proxy server designed to intercept, analyze, and log AI traffic (specifically ChatGPT) with Elasticsearch integration for comprehensive monitoring and analytics.

## Overview

Nexus Proxy is a Spring Boot application that implements a two-tier proxy architecture:
- **Primary Proxy** (port 8081): Routes all traffic, directing ChatGPT requests to the AI handling proxy
- **AI Handling Proxy** (port 8082): Specializes in intercepting and logging AI conversations

All intercepted AI messages are stored in Elasticsearch for real-time analysis and monitoring through Kibana.

## Features

- 🔐 **MITM Proxy**: SSL/TLS interception with certificate management
- 🤖 **AI Traffic Detection**: Automatically identifies and routes ChatGPT traffic
- 📊 **Elasticsearch Integration**: Real-time indexing of AI conversations
- 🔍 **Kibana Dashboards**: Visualize and analyze AI usage patterns
- 🛡️ **Authentication Filter**: Built-in security for proxy access
- ⚡ **SSE Processing**: Handles streaming responses from AI services
- 📝 **Request Parsing**: Extracts and structures AI conversation data

## Architecture

```
Client → Primary Proxy (8081) → AI Handling Proxy (8082) → ChatGPT
                                        ↓
                                  Elasticsearch (9200)
                                        ↓
                                   Kibana (5601)
```

### Key Components

- **ProxyServer**: Dual-proxy orchestration (direct + AI handling)
- **AiTrafficLoggingFilter**: Intercepts and logs AI traffic
- **ChatGptRequestParser**: Parses ChatGPT API requests
- **SseChunkProcessor**: Processes Server-Sent Events
- **AiMessageRepository**: Elasticsearch data access layer
- **AuthFilter**: Proxy authentication

## Prerequisites

- **Java 21** or higher
- **Maven 3.6+** (or use included wrapper)
- **Docker & Docker Compose** (for Elasticsearch/Kibana)
- **4GB RAM minimum** (recommended 8GB)

## Quick Start

### 1. Initialize the Environment

```bash
chmod +x init.sh
./init.sh
```

This script will:
- Verify Java 21+ installation
- Build the project with Maven
- Start Elasticsearch and Kibana containers
- Wait for services to be ready

### 2. Run the Application

```bash
# Using Maven wrapper
./mvnw spring-boot:run

# Or using Maven
mvn spring-boot:run

# Or run the JAR directly
java -jar target/ai-proxy.jar
```

### 3. Configure Your Browser

#### Install Certificate

Import `littleproxy-mitm.pem` into your browser or system trust store:

**Chrome/Edge:**
1. Settings → Privacy and security → Security → Manage certificates
2. Import `littleproxy-mitm.pem`
3. Trust for SSL/TLS

**Firefox:**
1. Settings → Privacy & Security → Certificates → View Certificates
2. Import → Select `littleproxy-mitm.pem`
3. Trust for websites

**macOS System:**
```bash
sudo security add-trusted-cert -d -r trustRoot -k /Library/Keychains/System.keychain littleproxy-mitm.pem
```

#### Set Proxy Configuration

- **HTTP Proxy**: localhost:8081
- **HTTPS Proxy**: localhost:8081
- **No Proxy**: localhost,127.0.0.1

## Configuration

### Application Properties

Edit `src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: ai-proxy-v1
  elasticsearch:
    uris: http://localhost:9200

proxy:
  port: 8081              # Primary proxy port
  upstream:
    port: 8082            # AI handling proxy port
```

### Environment Profiles

- **Development**: `application-dev.yml`
- **Local**: `application-local.yml` (gitignored)

Run with profile:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

## Docker Deployment

### Build Image

```bash
./mvnw clean package
docker build -t nexus-proxy:latest .
```

### Run with Docker Compose

```bash
cd env/local
docker-compose up -d
```

This starts:
- Nexus Proxy (port 8081)
- Elasticsearch (port 9200)
- Kibana (port 5601)

## Usage

### Monitor AI Conversations

1. Configure your browser to use the proxy (localhost:8081)
2. Visit ChatGPT and have conversations
3. Open Kibana: http://localhost:5601
4. Create an index pattern: `ai-proxy-message*`
5. View intercepted messages in Discover

### Elasticsearch Queries

```bash
# Get all AI messages
curl http://localhost:9200/ai-proxy-message/_search?pretty

# Search by user
curl -X POST http://localhost:9200/ai-proxy-message/_search?pretty \
  -H 'Content-Type: application/json' \
  -d '{"query": {"match": {"username": "user@example.com"}}}'
```

### Data Model

Each intercepted message contains:
- `id`: Unique message identifier
- `requestId`: Request correlation ID
- `clientIp`: Client IP address
- `username`: Authenticated user
- `userQuestion`: User's input to AI
- `rawResponse`: Raw AI response
- `parsedResponse`: Structured response
- `requestTime`: Timestamp

## Development

### Build from Source

```bash
./mvnw clean install
```

### Run Tests

```bash
./mvnw test
```

### Enable Debug Logging

Uncomment in `application.yml`:
```yaml
logging:
  level:
    com.bonsay.aiproxy: DEBUG
```

## Troubleshooting

### Certificate Issues

If you see SSL errors:
1. Ensure `littleproxy-mitm.pem` is properly imported
2. Restart your browser after importing
3. Check certificate validity: `openssl x509 -in littleproxy-mitm.pem -text -noout`

### Elasticsearch Connection Failed

```bash
# Check if Elasticsearch is running
curl http://localhost:9200/_cluster/health

# Restart Elasticsearch
cd env/local && docker-compose restart elasticsearch
```

### Proxy Not Intercepting Traffic

1. Verify proxy settings in browser
2. Check application logs for errors
3. Ensure both proxy servers started:
   - Primary: port 8081
   - AI Handling: port 8082

### Port Already in Use

```bash
# Find process using port 8081
lsof -i :8081

# Kill the process
kill -9 <PID>
```

## Security Considerations

⚠️ **Important**: This proxy performs MITM on HTTPS traffic.

- Only use in controlled environments
- Never use on public networks without authorization
- Certificate (`littleproxy-mitm.pem`) should be kept secure
- Implement proper authentication in production
- Review AuthFilter implementation for your security needs

## Technology Stack

- **Framework**: Spring Boot 3.5.5
- **Proxy Library**: LittleProxy + MITM extension
- **Database**: Elasticsearch 9.1.1
- **Visualization**: Kibana 9.1.1
- **Build Tool**: Maven
- **Java Version**: 21

## Project Structure

```
nexus-proxy/
├── src/
│   ├── main/
│   │   ├── java/com/bonsay/aiproxy/
│   │   │   ├── config/          # Configuration classes
│   │   │   ├── domain/          # Data models
│   │   │   ├── filter/          # Proxy filters
│   │   │   ├── repository/      # Data repositories
│   │   │   ├── security/        # Authentication
│   │   │   └── service/         # Business logic
│   │   └── resources/
│   │       └── application.yml
│   └── test/
├── env/
│   ├── local/                   # Local development
│   └── dev/                     # Development environment
├── Dockerfile
├── pom.xml
├── init.sh
└── README.md
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## License

[Add your license here]

## Support

For issues and questions:
- Create an issue on the repository
- Check existing documentation
- Review logs in `logs/` directory

## Roadmap

- [ ] Support for additional AI providers (Claude, Gemini, etc.)
- [ ] Enhanced authentication mechanisms
- [ ] Real-time alerting for specific patterns
- [ ] Advanced analytics dashboards
- [ ] Multi-tenant support
- [ ] API for programmatic access

---

**Note**: This tool is intended for monitoring and analytics in authorized environments. Ensure compliance with applicable laws and regulations when intercepting network traffic.
