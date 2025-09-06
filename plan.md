# Microsoft Teams Bot - Spring Boot Self-Hosted Implementation Plan

## Project Overview

This document provides a complete implementation plan for a self-hosted Microsoft Teams bot using Spring Boot. The bot will echo back user messages as a starting point for more complex functionality.

## Architecture

```
User → Teams Client → Bot Framework Service (Azure) → Your Spring Boot App (Self-Hosted) → Response back through same path
```

## Project Structure

```
teams-echo-bot/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── company/
│       │           └── teamsbot/
│       │               ├── TeamsBotApplication.java
│       │               ├── config/
│       │               │   ├── BotConfiguration.java
│       │               │   └── SecurityConfiguration.java
│       │               ├── controller/
│       │               │   └── BotController.java
│       │               ├── bot/
│       │               │   ├── EchoBot.java
│       │               │   └── TeamsActivityHandler.java
│       │               └── service/
│       │                   └── BotFrameworkService.java
│       └── resources/
│           ├── application.properties
│           └── application-prod.properties
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── manifest/
│   └── manifest.json
└── README.md
```

## Implementation Files

### 1. pom.xml

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.company</groupId>
    <artifactId>teams-echo-bot</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <name>Teams Echo Bot</name>
    <description>Self-hosted Microsoft Teams Bot using Spring Boot</description>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>

    <properties>
        <java.version>17</java.version>
        <bot.builder.version>4.14.0</bot.builder.version>
    </properties>

    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Bot Framework SDK -->
        <dependency>
            <groupId>com.microsoft.bot</groupId>
            <artifactId>bot-builder</artifactId>
            <version>${bot.builder.version}</version>
        </dependency>

        <dependency>
            <groupId>com.microsoft.bot</groupId>
            <artifactId>bot-connector</artifactId>
            <version>${bot.builder.version}</version>
        </dependency>

        <dependency>
            <groupId>com.microsoft.bot</groupId>
            <artifactId>bot-integration-spring</artifactId>
            <version>${bot.builder.version}</version>
        </dependency>

        <!-- Logging -->
        <dependency>
            <groupId>ch.qos.logback</groupId>
            <artifactId>logback-classic</artifactId>
        </dependency>

        <!-- Configuration -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-configuration-processor</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>

        <!-- Lombok (optional but recommended) -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### 2. TeamsBotApplication.java

```java
package com.company.teamsbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.company.teamsbot", "com.microsoft.bot.integration.spring"})
public class TeamsBotApplication {
    public static void main(String[] args) {
        SpringApplication.run(TeamsBotApplication.class, args);
    }
}
```

### 3. BotConfiguration.java

```java
package com.company.teamsbot.config;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.connector.authentication.*;
import com.microsoft.bot.integration.BotFrameworkHttpAdapter;
import com.microsoft.bot.integration.Configuration;
import com.microsoft.bot.integration.spring.BotController;
import com.microsoft.bot.integration.spring.BotDependencyConfiguration;
import com.company.teamsbot.bot.EchoBot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@org.springframework.context.annotation.Configuration
@Import({BotController.class})
public class BotConfiguration extends BotDependencyConfiguration {
    
    private static final Logger logger = LoggerFactory.getLogger(BotConfiguration.class);
    
    @Value("${microsoft.app.id}")
    private String appId;
    
    @Value("${microsoft.app.password}")
    private String appPassword;
    
    @Bean
    public CredentialProvider credentialProvider() {
        return new SimpleCredentialProvider(appId, appPassword);
    }
    
    @Bean
    public ChannelProvider channelProvider() {
        return new SimpleChannelProvider();
    }
    
    @Bean
    public BotFrameworkHttpAdapter botFrameworkHttpAdapter(
            CredentialProvider credentialProvider,
            ChannelProvider channelProvider) {
        
        BotFrameworkHttpAdapter adapter = new BotFrameworkHttpAdapter(
            credentialProvider,
            channelProvider
        );
        
        adapter.setOnTurnError((turnContext, exception) -> {
            logger.error("Error in bot", exception);
            return turnContext.sendActivity(
                MessageFactory.text("Sorry, an error occurred. Please try again.")
            ).thenApply(resourceResponse -> null);
        });
        
        return adapter;
    }
    
    @Bean
    public Bot bot() {
        return new EchoBot();
    }
}
```

### 4. EchoBot.java

```java
package com.company.teamsbot.bot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.schema.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class EchoBot extends ActivityHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(EchoBot.class);
    
    @Override
    protected CompletableFuture<Void> onMessageActivity(TurnContext turnContext) {
        logger.info("Received message: {}", turnContext.getActivity().getText());
        
        String receivedText = turnContext.getActivity().getText();
        String replyText = String.format("Echo: %s", receivedText);
        
        // Remove mentions from the text in Teams
        if (turnContext.getActivity().getChannelId().equals("msteams")) {
            Mention[] mentions = turnContext.getActivity().getMentions().toArray(new Mention[0]);
            for (Mention mention : mentions) {
                receivedText = receivedText.replace(mention.getText(), "").trim();
            }
            replyText = String.format("Echo: %s", receivedText);
        }
        
        return turnContext.sendActivity(MessageFactory.text(replyText))
            .thenApply(sendResult -> null);
    }
    
    @Override
    protected CompletableFuture<Void> onMembersAdded(
            List<ChannelAccount> membersAdded,
            TurnContext turnContext) {
        
        String welcomeText = "Hello! I'm the Echo Bot. I'll repeat back whatever you say to me.";
        
        return membersAdded.stream()
            .filter(member -> !member.getId().equals(turnContext.getActivity().getRecipient().getId()))
            .map(member -> turnContext.sendActivity(
                MessageFactory.text(String.format("Welcome %s! %s", member.getName(), welcomeText))
            ))
            .reduce(CompletableFuture.completedFuture(null), 
                (prev, curr) -> prev.thenCompose(v -> curr))
            .thenApply(resourceResponse -> null);
    }
}
```

### 5. TeamsActivityHandler.java (Optional - for Teams-specific features)

```java
package com.company.teamsbot.bot;

import com.microsoft.bot.builder.TurnContext;
import com.microsoft.bot.builder.teams.TeamsActivityHandler;
import com.microsoft.bot.schema.ChannelAccount;
import com.microsoft.bot.schema.teams.TeamsChannelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

public class TeamsEchoBot extends TeamsActivityHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(TeamsEchoBot.class);
    
    @Override
    protected CompletableFuture<Void> onMessageActivity(TurnContext turnContext) {
        logger.info("Teams message received: {}", turnContext.getActivity().getText());
        
        String text = turnContext.getActivity().getText();
        
        // Remove bot mentions for Teams
        text = removeMentions(turnContext, text);
        
        String replyText = String.format("Echo: %s", text);
        
        return turnContext.sendActivity(MessageFactory.text(replyText))
            .thenApply(sendResult -> null);
    }
    
    private String removeMentions(TurnContext turnContext, String text) {
        if (turnContext.getActivity().getMentions() != null) {
            for (var mention : turnContext.getActivity().getMentions()) {
                text = text.replace(mention.getText(), "").trim();
            }
        }
        return text;
    }
    
    @Override
    protected CompletableFuture<Void> onTeamsChannelCreated(
            ChannelInfo channelInfo,
            TeamInfo teamInfo,
            TurnContext turnContext) {
        
        String message = String.format("Channel '%s' was created. Echo Bot is ready!", 
                                     channelInfo.getName());
        return turnContext.sendActivity(MessageFactory.text(message))
            .thenApply(sendResult -> null);
    }
}
```

### 6. BotController.java (Custom version for more control)

```java
package com.company.teamsbot.controller;

import com.microsoft.bot.builder.Bot;
import com.microsoft.bot.builder.BotFrameworkAdapter;
import com.microsoft.bot.schema.Activity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.CompletionException;

@RestController
@RequestMapping("/api")
public class BotController {
    
    private static final Logger logger = LoggerFactory.getLogger(BotController.class);
    
    @Autowired
    private BotFrameworkAdapter adapter;
    
    @Autowired
    private Bot bot;
    
    @PostMapping("/messages")
    public ResponseEntity<?> incoming(
            @RequestBody Activity activity,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletRequest request,
            HttpServletResponse response) {
        
        logger.info("Received activity: Type={}, Text={}", 
                   activity.getType(), 
                   activity.getText());
        
        try {
            adapter.processActivity(authHeader, activity, 
                (turnContext) -> bot.onTurn(turnContext))
                .exceptionally(exception -> {
                    logger.error("Error processing activity", exception);
                    return null;
                })
                .join();
            
            return ResponseEntity.ok().build();
        } catch (Exception ex) {
            logger.error("Error in message endpoint", ex);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Bot is running");
    }
}
```

### 7. application.properties

```properties
# Server Configuration
server.port=3978
server.servlet.context-path=/

# Bot Framework Configuration
microsoft.app.id=${BOT_APP_ID:YOUR_APP_ID_HERE}
microsoft.app.password=${BOT_APP_PASSWORD:YOUR_APP_PASSWORD_HERE}

# Logging
logging.level.root=INFO
logging.level.com.company.teamsbot=DEBUG
logging.level.com.microsoft.bot=DEBUG
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %msg%n

# Actuator endpoints for health monitoring
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=always

# Application Info
info.app.name=Teams Echo Bot
info.app.version=1.0.0
info.app.description=Self-hosted Teams Bot

# SSL/TLS Configuration (if terminating SSL at Spring Boot level)
# server.ssl.key-store=/path/to/keystore.p12
# server.ssl.key-store-password=password
# server.ssl.key-store-type=PKCS12
# server.ssl.key-alias=tomcat
```

### 8. Dockerfile

```dockerfile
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
```

### 9. docker-compose.yml

```yaml
version: '3.8'

services:
  teams-bot:
    build: .
    container_name: teams-echo-bot
    ports:
      - "3978:3978"
    environment:
      - BOT_APP_ID=${BOT_APP_ID}
      - BOT_APP_PASSWORD=${BOT_APP_PASSWORD}
      - JAVA_OPTS=-Xms256m -Xmx512m
    restart: unless-stopped
    networks:
      - bot-network
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:3978/api/health"]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 40s

  # Optional: Add nginx for SSL termination
  nginx:
    image: nginx:alpine
    container_name: teams-bot-nginx
    ports:
      - "443:443"
      - "80:80"
    volumes:
      - ./nginx/nginx.conf:/etc/nginx/nginx.conf
      - ./nginx/certs:/etc/nginx/certs
    depends_on:
      - teams-bot
    networks:
      - bot-network

networks:
  bot-network:
    driver: bridge
```

### 10. nginx/nginx.conf (for SSL termination)

```nginx
events {
    worker_connections 1024;
}

http {
    upstream bot_backend {
        server teams-bot:3978;
    }

    server {
        listen 80;
        server_name your-bot-domain.com;
        return 301 https://$server_name$request_uri;
    }

    server {
        listen 443 ssl http2;
        server_name your-bot-domain.com;

        ssl_certificate /etc/nginx/certs/fullchain.pem;
        ssl_certificate_key /etc/nginx/certs/privkey.pem;
        
        ssl_protocols TLSv1.2 TLSv1.3;
        ssl_ciphers HIGH:!aNULL:!MD5;
        ssl_prefer_server_ciphers on;

        location /api/messages {
            proxy_pass http://bot_backend;
            proxy_http_version 1.1;
            proxy_set_header Upgrade $http_upgrade;
            proxy_set_header Connection 'upgrade';
            proxy_set_header Host $host;
            proxy_cache_bypass $http_upgrade;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
        }

        location /api/health {
            proxy_pass http://bot_backend;
            proxy_set_header Host $host;
        }
    }
}
```

### 11. manifest/manifest.json (Teams App Manifest)

```json
{
    "$schema": "https://developer.microsoft.com/en-us/json-schemas/teams/v1.16/MicrosoftTeams.schema.json",
    "manifestVersion": "1.16",
    "version": "1.0.0",
    "id": "YOUR-UNIQUE-APP-ID-HERE",
    "packageName": "com.company.teamsbot",
    "developer": {
        "name": "Your Company",
        "websiteUrl": "https://your-company.com",
        "privacyUrl": "https://your-company.com/privacy",
        "termsOfUseUrl": "https://your-company.com/terms"
    },
    "icons": {
        "color": "color.png",
        "outline": "outline.png"
    },
    "name": {
        "short": "Echo Bot",
        "full": "Echo Bot for Microsoft Teams"
    },
    "description": {
        "short": "A bot that echoes your messages",
        "full": "This bot will echo back any message you send to it. Perfect for testing and as a starting point for more complex bots."
    },
    "accentColor": "#FFFFFF",
    "bots": [
        {
            "botId": "YOUR-BOT-APP-ID-HERE",
            "scopes": [
                "personal",
                "team",
                "groupchat"
            ],
            "supportsFiles": false,
            "isNotificationOnly": false,
            "commandLists": [
                {
                    "scopes": ["personal", "team", "groupchat"],
                    "commands": [
                        {
                            "title": "help",
                            "description": "Shows help message"
                        },
                        {
                            "title": "echo",
                            "description": "Echoes your message"
                        }
                    ]
                }
            ]
        }
    ],
    "permissions": [
        "identity",
        "messageTeamMembers"
    ],
    "validDomains": [
        "your-bot-domain.com"
    ]
}
```

### 12. Build and Deployment Script (deploy.sh)

```bash
#!/bin/bash

# Build script for Teams Echo Bot

echo "Building Teams Echo Bot..."

# Clean and build
mvn clean package

# Build Docker image
docker build -t teams-echo-bot:latest .

# Run with docker-compose
docker-compose up -d

echo "Bot deployed successfully!"
echo "Health check: http://localhost:3978/api/health"
```

## Testing Files

### 13. EchoBotTest.java

```java
package com.company.teamsbot.bot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.connector.Channels;
import com.microsoft.bot.schema.Activity;
import com.microsoft.bot.schema.ActivityTypes;
import com.microsoft.bot.schema.ChannelAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class EchoBotTest {
    
    private EchoBot bot;
    private TestAdapter adapter;
    
    @BeforeEach
    public void setUp() {
        bot = new EchoBot();
        adapter = new TestAdapter();
    }
    
    @Test
    public void testEchoMessage() {
        adapter.use(new AutoSaveStateMiddleware())
            .test("Hello", "Echo: Hello")
            .test("How are you?", "Echo: How are you?")
            .assertReply(activity -> {
                assertEquals("Echo: Test", activity.getText());
            });
    }
    
    @Test
    public void testWelcomeMessage() {
        Activity memberAdded = new Activity(ActivityTypes.CONVERSATION_UPDATE);
        ChannelAccount member = new ChannelAccount();
        member.setId("user1");
        member.setName("Test User");
        memberAdded.setMembersAdded(List.of(member));
        
        adapter.processActivity(memberAdded, turnContext -> {
            return bot.onTurn(turnContext);
        }).join();
        
        // Verify welcome message was sent
        assertEquals(1, adapter.activeQueue.size());
        assertTrue(adapter.activeQueue.get(0).getText().contains("Welcome"));
    }
}
```

## Development Workflow

### Local Development with ngrok

```bash
# 1. Start Spring Boot application locally
mvn spring-boot:run

# 2. Start ngrok tunnel
ngrok http 3978

# 3. Update Bot Framework with ngrok URL
# Go to Azure Portal > Bot Channels Registration > Settings
# Update Messaging endpoint to: https://YOUR-NGROK-ID.ngrok.io/api/messages
```

## Security Considerations

### 1. SecurityConfiguration.java

```java
package com.company.teamsbot.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for bot endpoints
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/messages")
            )
            // Allow public access to bot endpoints
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/api/messages").permitAll()
                .requestMatchers("/api/health").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .anyRequest().authenticated()
            );
        
        return http.build();
    }
}
```

## Environment Variables

Create a `.env` file for local development:

```env
BOT_APP_ID=your-app-id-from-azure
BOT_APP_PASSWORD=your-app-password-from-azure
SERVER_URL=https://your-domain.com
```

## Monitoring and Logging

### logback.xml

```xml
<configuration>
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/teams-bot.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/teams-bot.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="FILE"/>
        <appender-ref ref="CONSOLE"/>
    </root>
    
    <logger name="com.company.teamsbot" level="DEBUG"/>
</configuration>
```

## Production Deployment Checklist

- [ ] SSL Certificate configured and valid
- [ ] Domain name configured
- [ ] Environment variables set securely
- [ ] Logging configured appropriately
- [ ] Health checks working
- [ ] Rate limiting implemented
- [ ] Error handling comprehensive
- [ ] Monitoring/alerting set up
- [ ] Backup strategy defined
- [ ] Security headers configured
- [ ] Bot Framework registration complete
- [ ] Teams manifest uploaded
- [ ] Testing completed in Teams client

## Extended Features Template

### Command Handler Pattern

```java
package com.company.teamsbot.bot.handlers;

import java.util.Map;
import java.util.HashMap;
import java.util.function.Function;
import com.microsoft.bot.builder.TurnContext;
import java.util.concurrent.CompletableFuture;

public class CommandHandler {
    
    private final Map<String, Function<TurnContext, CompletableFuture<Void>>> commands;
    
    public CommandHandler() {
        commands = new HashMap<>();
        registerCommands();
    }
    
    private void registerCommands() {
        commands.put("help", this::handleHelp);
        commands.put("echo", this::handleEcho);
        commands.put("status", this::handleStatus);
        // Add more commands here
    }
    
    public CompletableFuture<Void> handle(TurnContext turnContext, String command, String args) {
        var handler = commands.getOrDefault(command.toLowerCase(), this::handleUnknown);
        return handler.apply(turnContext);
    }
    
    private CompletableFuture<Void> handleHelp(TurnContext context) {
        String helpText = "Available commands:\n" +
                         "/help - Show this message\n" +
                         "/echo [text] - Echo back your message\n" +
                         "/status - Show bot status";
        return context.sendActivity(MessageFactory.text(helpText))
            .thenApply(result -> null);
    }
    
    private CompletableFuture<Void> handleEcho(TurnContext context) {
        // Implementation
        return CompletableFuture.completedFuture(null);
    }
    
    private CompletableFuture<Void> handleStatus(TurnContext context) {
        // Implementation
        return CompletableFuture.completedFuture(null);
    }
    
    private CompletableFuture<Void> handleUnknown(TurnContext context) {
        return context.sendActivity(MessageFactory.text("Unknown command. Type /help for available commands."))
            .thenApply(result -> null);
    }
}
```

## Troubleshooting Guide

### Common Issues and Solutions

1. **401 Unauthorized Error**
   - Verify App ID and Password are correct
   - Check if the bot is registered in Azure
   - Ensure the messaging endpoint is correctly configured

2. **Bot not responding in Teams**
   - Verify the bot is installed in Teams
   - Check if the messaging endpoint is reachable
   - Review logs for errors

3. **SSL Certificate Issues**
   - Ensure certificate is valid and trusted by Microsoft
   - Certificate must match the domain name
   - Check certificate chain is complete

4. **Message not received**
   - Verify ngrok is running (for local development)
   - Check firewall rules
   - Ensure port 3978 (or configured port) is accessible

## Next Steps

1. Add persistent storage (database)
2. Implement conversation state management
3. Add more complex command handlers
4. Integrate with external services
5. Implement proactive messaging
6. Add adaptive cards for rich interactions
7. Implement user authentication
8. Add multi-language support