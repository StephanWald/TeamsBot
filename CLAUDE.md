# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Microsoft Teams Echo Bot built with Spring Boot and the Microsoft Bot Framework SDK for Java. The bot echoes back messages sent to it and serves as a foundation for building more complex Teams bots.

## Build and Development Commands

### Maven Commands
```bash
# Build the project
mvn clean compile

# Run tests
mvn test

# Package the application
mvn clean package

# Run the application locally
mvn spring-boot:run

# Run with specific profiles
mvn spring-boot:run -Dspring-boot.run.profiles=prod

# Run a single test class
mvn test -Dtest=YourTestClassName

# Run a single test method
mvn test -Dtest=YourTestClassName#testMethodName
```

### Docker Commands
```bash
# Build Docker image
docker build -t teams-echo-bot:latest .

# Run with Docker
docker run -p 3978:3978 -e BOT_APP_ID=your-id -e BOT_APP_PASSWORD=your-password teams-echo-bot:latest

# Run with docker-compose
docker-compose up -d

# View logs
docker-compose logs -f

# Stop the application
docker-compose down
```

## Project Configuration

### Environment Setup
The project requires Azure Bot credentials. Set these environment variables:
- `BOT_APP_ID`: Your bot's app ID from Azure AD registration
- `BOT_APP_PASSWORD`: Your bot's client secret from Azure AD

Or update `src/main/resources/application.properties`:
```properties
microsoft.app.id=YOUR_APP_ID_HERE
microsoft.app.password=YOUR_APP_PASSWORD_HERE
```

### Java Version
The project is configured for Java 17 (Spring Boot 3.x requirement).

## Architecture Notes

### Project Structure
- `com.company.teamsbot` - Root package
  - `TeamsBotApplication.java` - Spring Boot main class
  - `config/` - Configuration classes
    - `BotConfiguration.java` - Bot Framework configuration
  - `bot/` - Bot implementation
    - `EchoBot.java` - Main bot logic extending ActivityHandler
  - `controller/` - REST endpoints
    - `BotController.java` - Handles incoming messages at `/api/messages`

### Key Endpoints
- `POST /api/messages` - Receives messages from Bot Framework
- `GET /api/health` - Health check endpoint

### Teams Integration
The bot removes @mentions in Teams channels before processing messages. It supports personal chats, team channels, and group chats.

### Deployment Notes
- Default port: 3978
- Requires HTTPS endpoint for production (use nginx or configure SSL in Spring Boot)
- Teams app manifest must be uploaded to Teams Admin Center or sideloaded