package ru.skypro.recommendation.bot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BotMessageServiceIntegrationTest {

    @Autowired
    private BotMessageService botMessageService;

    @Test
    void returnsFormattedRecommendationsForUserFromDatabase() {
        String response = botMessageService.handleMessage("/recommend quintin.deckow");

        assertTrue(response.startsWith("Здравствуйте Rolf Bogisich\nНовые продукты для вас:"));
        assertTrue(response.contains("\n- Invest 500\n  Откройте свой путь к успеху"));
        assertTrue(response.contains("\n- Top Saving\n  Откройте свою собственную «Копилку»"));
    }

    @Test
    void returnsNotFoundForUnknownUsername() {
        assertEquals(
                BotMessageService.NOT_FOUND_MESSAGE,
                botMessageService.handleMessage("/recommend missing.user")
        );
    }
}
