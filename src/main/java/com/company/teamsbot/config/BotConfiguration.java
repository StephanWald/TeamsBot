package com.company.teamsbot.config;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.connector.authentication.*;
import com.microsoft.bot.integration.BotFrameworkHttpAdapter;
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
    public CredentialProvider getCredentialProvider() {
        return new SimpleCredentialProvider(appId, appPassword);
    }
    
    @Bean
    public ChannelProvider getChannelProvider() {
        return new SimpleChannelProvider();
    }
    
    @Bean
    public BotFrameworkHttpAdapter getBotFrameworkHttpAdaptor() {
        
        BotFrameworkHttpAdapter adapter = new BotFrameworkHttpAdapter(
            getCredentialProvider(),
            getChannelProvider()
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
    public Bot getBot() {
        return new EchoBot();
    }
}