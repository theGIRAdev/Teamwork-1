package ru.skypro.recommendation.bot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

public class RecommendationBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(RecommendationBot.class);

    private final TelegramBotProperties properties;
    private final BotMessageService botMessageService;

    public RecommendationBot(
            TelegramBotProperties properties,
            BotMessageService botMessageService) {
        super(properties.getToken());
        this.properties = properties;
        this.botMessageService = botMessageService;
    }

    @Override
    public String getBotUsername() {
        return properties.getUsername();
    }

    @Override
    public String getBotToken() {
        return properties.getToken();
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update == null || !update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        Message incomingMessage = update.getMessage();
        String response = botMessageService.handleMessage(incomingMessage.getText());
        SendMessage outgoingMessage = new SendMessage(incomingMessage.getChatId().toString(), response);
        try {
            execute(outgoingMessage);
        } catch (TelegramApiException exception) {
            log.error("Failed to send Telegram message", exception);
        }
    }
}
