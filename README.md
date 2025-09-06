# Teams Echo Bot - Setup Guide

## Overview

This is a self-hosted Microsoft Teams bot built with Spring Boot that echoes back user messages. The bot runs on your own infrastructure while using minimal Azure services for Teams integration.

## Architecture

```
Teams Client → Bot Framework Service (Azure) → Your Spring Boot App → Response
```

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- Microsoft 365 account with Teams
- Azure account (free tier is sufficient)
- SSL certificate for production deployment
- Domain name (for production) or ngrok (for development)

## Quick Start

### Step 1: Azure Bot Registration Setup

#### 1.1 Create Azure AD App Registration

1. Go to [Azure Portal](https://portal.azure.com)
2. Navigate to **Azure Active Directory** → **App registrations**
3. Click **New registration**
4. Configure the app:
    - **Name**: `TeamsEchoBot` (or your preferred name)
    - **Supported account types**: Select "Accounts in any organizational directory (Any Azure AD directory - Multitenant)"
    - **Redirect URI**: Leave blank for now
5. Click **Register**
6. **Save these values**:
    - **Application (client) ID**: `YOUR_APP_ID`
    - **Directory (tenant) ID**: `YOUR_TENANT_ID`

#### 1.2 Create Client Secret

1. In your app registration, go to **Certificates & secrets**
2. Click **New client secret**
3. Add description: `Teams Bot Secret`
4. Choose expiration period (recommend 24 months for production)
5. Click **Add**
6. **IMMEDIATELY copy and save the secret value** - you won't be able to see it again!
    - **Client Secret**: `YOUR_APP_PASSWORD`

#### 1.3 Create Bot Channels Registration

1. In Azure Portal, click **Create a resource**
2. Search for **Bot Channels Registration** (NOT "Azure Bot" or "Web App Bot")
3. Click **Create**
4. Fill in the details:
    - **Bot handle**: `teams-echo-bot` (must be globally unique)
    - **Subscription**: Your Azure subscription
    - **Resource group**: Create new or use existing
    - **Location**: Choose nearest to you
    - **Pricing tier**: F0 (Free)
    - **Microsoft App ID**: Select "Use existing app registration"
    - **Existing App ID**: Paste your App ID from step 1.1
    - **Existing App Password**: Paste your secret from step 1.2
5. Click **Review + create** then **Create**

#### 1.4 Configure Messaging Endpoint

1. Go to your Bot Channels Registration resource
2. Click **Configuration** under Settings
3. Set **Messaging endpoint**:
    - For development: `https://YOUR-NGROK-ID.ngrok.io/api/messages`
    - For production: `https://your-domain.com/api/messages`
4. Click **Apply**

#### 1.5 Enable Teams Channel

1. In your Bot Channels Registration, click **Channels**
2. Click **Microsoft Teams** icon
3. Agree to Terms of Service
4. Click **Save**
5. Verify Teams shows as "Running" in the channels list

### Step 2: Local Development Setup

#### 2.1 Clone and Configure

```bash
# Clone the repository (or create from the implementation plan)
git clone <your-repo-url>
cd teams-echo-bot

# Create application.properties with your credentials
cat > src/main/resources/application.properties << EOF
server.port=3978
microsoft.app.id=YOUR_APP_ID_HERE
microsoft.app.password=YOUR_APP_PASSWORD_HERE
logging.level.com.company.teamsbot=DEBUG
EOF
```

#### 2.2 Build and Run Locally

```bash
# Build the application
mvn clean package

# Run the application
mvn spring-boot:run
```

#### 2.3 Set Up ngrok Tunnel

```bash
# Install ngrok if not already installed
# Download from: https://ngrok.com/download

# Start ngrok tunnel
ngrok http 3978

# Copy the HTTPS URL (e.g., https://abc123.ngrok.io)
```

#### 2.4 Update Bot Messaging Endpoint

1. Go back to Azure Portal → Your Bot Channels Registration
2. Update **Messaging endpoint** to: `https://YOUR-NGROK-ID.ngrok.io/api/messages`
3. Click **Apply**

### Step 3: Teams App Setup

#### 3.1 Create Teams App Package

1. Create a folder called `manifest`
2. Add three files:
    - `manifest.json` (from implementation plan, update with your App ID)
    - `color.png` (192x192 pixel color icon)
    - `outline.png` (32x32 pixel outline icon)

3. Update `manifest.json`:
```json
{
    "id": "unique-guid-here",  // Generate at https://www.guidgenerator.com/
    "bots": [{
        "botId": "YOUR_APP_ID_HERE",  // Your Azure App ID
        ...
    }],
    "validDomains": [
        "YOUR-NGROK-ID.ngrok.io"  // Or your production domain
    ]
}
```

4. Create the app package:
```bash
cd manifest
zip -r ../teams-app.zip *
cd ..
```

#### 3.2 Install in Teams

1. Open Microsoft Teams
2. Go to **Apps** → **Manage your apps**
3. Click **Upload an app** → **Upload a custom app**
4. Select your `teams-app.zip` file
5. Click **Add** to install to personal scope
6. Optional: Add to a team or group chat

### Step 4: Test the Bot

1. In Teams, find your bot in the Apps section
2. Start a chat with the bot
3. Send a message like "Hello"
4. Bot should respond with "Echo: Hello"

## Production Deployment

### Option 1: Using Docker

```bash
# Build Docker image
docker build -t teams-echo-bot:latest .

# Run with environment variables
docker run -d \
  -p 3978:3978 \
  -e BOT_APP_ID=your-app-id \
  -e BOT_APP_PASSWORD=your-app-password \
  --name teams-bot \
  teams-echo-bot:latest
```

### Option 2: Direct Deployment

```bash
# Build the JAR
mvn clean package

# Run on server
java -jar target/teams-echo-bot-1.0.0.jar \
  --microsoft.app.id=YOUR_APP_ID \
  --microsoft.app.password=YOUR_APP_PASSWORD
```

### SSL/TLS Setup

For production, you need HTTPS with a valid SSL certificate:

1. **Option A: Use a reverse proxy (Recommended)**
    - Set up Nginx/Apache with SSL
    - Proxy requests to Spring Boot on port 3978
    - See nginx.conf in implementation plan

2. **Option B: Configure SSL in Spring Boot**
   ```properties
   server.ssl.key-store=/path/to/keystore.p12
   server.ssl.key-store-password=your-password
   server.ssl.key-store-type=PKCS12
   server.port=443
   ```

### Update Production Endpoint

1. Go to Azure Portal → Bot Channels Registration
2. Update **Messaging endpoint** to: `https://your-production-domain.com/api/messages`
3. Update Teams manifest `validDomains` with your production domain
4. Repackage and update the Teams app

## Monitoring

### Health Check
```bash
curl https://your-domain.com/api/health
```

### Logs
- Application logs: `logs/teams-bot.log`
- Docker logs: `docker logs teams-bot`

### Metrics
Access Spring Boot Actuator endpoints:
- Health: `/actuator/health`
- Info: `/actuator/info`
- Metrics: `/actuator/metrics`

## Troubleshooting

### Bot Not Responding

1. **Check Azure Configuration**
   ```bash
   # Verify endpoint is reachable
   curl -X POST https://your-endpoint/api/messages
   # Should return 401 (expected without proper auth)
   ```

2. **Verify Credentials**
    - Ensure App ID and Password match Azure registration
    - Check password hasn't expired

3. **Check Logs**
   ```bash
   # Local
   tail -f logs/teams-bot.log
   
   # Docker
   docker logs -f teams-bot
   ```

### 401 Unauthorized Errors

- Verify App ID and Password are correct
- Ensure bot is registered in correct tenant
- Check if client secret has expired

### SSL Certificate Issues

- Certificate must be valid and trusted
- Full certificate chain must be provided
- Domain name must match certificate

### Messages Not Received

- Verify ngrok is running (development)
- Check firewall allows incoming HTTPS
- Ensure messaging endpoint is correct in Azure

## Security Best Practices

1. **Never commit credentials**
   ```bash
   # Add to .gitignore
   application.properties
   .env
   *.p12
   *.jks
   ```

2. **Use environment variables for production**
   ```bash
   export BOT_APP_ID=your-id
   export BOT_APP_PASSWORD=your-password
   ```

3. **Rotate secrets regularly**
    - Set calendar reminder for secret expiration
    - Have process for updating secrets

4. **Implement rate limiting**
    - Add rate limiting middleware
    - Monitor for abuse

5. **Log security events**
    - Failed authentication attempts
    - Unusual activity patterns

## Development Workflow

### Local Development Cycle

1. Make code changes
2. Run `mvn spring-boot:run`
3. Test in Teams
4. Check logs for errors
5. Iterate

### Adding New Features

1. Extend `EchoBot` class
2. Add command handlers
3. Update manifest if adding commands
4. Test locally
5. Deploy to production

## Common Commands

### Maven Commands
```bash
# Clean build
mvn clean package

# Run tests
mvn test

# Run with debug
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
```

### Docker Commands
```bash
# Build image
docker build -t teams-bot:latest .

# Run container
docker-compose up -d

# View logs
docker-compose logs -f

# Stop container
docker-compose down
```

### Teams App Commands
```bash
# Package Teams app
cd manifest && zip -r ../app.zip * && cd ..

# Validate manifest
# Use Teams App Validation in Developer Portal
```

## Support and Resources

### Documentation
- [Bot Framework Documentation](https://docs.microsoft.com/en-us/azure/bot-service/)
- [Teams Bot Documentation](https://docs.microsoft.com/en-us/microsoftteams/platform/bots/what-are-bots)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)

### Common Issues
- [Bot Framework Issues](https://github.com/Microsoft/BotBuilder-Java/issues)
- [Teams Platform Issues](https://github.com/MicrosoftDocs/msteams-docs/issues)

### Community
- [Stack Overflow - botframework tag](https://stackoverflow.com/questions/tagged/botframework)
- [Microsoft Teams Developer Community](https://techcommunity.microsoft.com/t5/microsoft-teams/ct-p/MicrosoftTeams)

## License

[Your License Here]

## Contributing

[Your Contributing Guidelines Here]

---

**Note**: This is a starter template. For production use, ensure you implement proper error handling, security measures, and monitoring.