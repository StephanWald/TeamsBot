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