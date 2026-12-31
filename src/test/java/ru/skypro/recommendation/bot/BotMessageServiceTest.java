package ru.skypro.recommendation.bot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.RecommendationResponse;
import ru.skypro.recommendation.dto.UserInfo;
import ru.skypro.recommendation.repository.UserRepository;
import ru.skypro.recommendation.service.RecommendationService;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BotMessageServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RecommendationService recommendationService;

    private BotMessageService botMessageService;

    @BeforeEach
    void setUp() {
        botMessageService = new BotMessageService(userRepository, recommendationService);
    }

    @Test
    void returnsGreetingAndHelpOnFirstMessage() {
        String response = botMessageService.handleMessage("/start");

        assertTrue(response.contains("Здравствуйте"));
        assertTrue(response.contains("/recommend username"));
        verifyNoInteractions(userRepository, recommendationService);
    }

    @Test
    void returnsHelpForUnknownCommandAndIncompleteRecommendCommand() {
        assertTrue(botMessageService.handleMessage("привет").contains("/recommend username"));
        assertTrue(botMessageService.handleMessage("/recommend").contains("/recommend username"));
        verifyNoInteractions(userRepository, recommendationService);
    }

    @Test
    void returnsFormattedRecommendationsForSingleUser() {
        UUID userId = UUID.randomUUID();
        UserInfo user = new UserInfo(userId, "sheron.berge", "Ernest", "Sporer");
        RecommendationDto first = new RecommendationDto(
                "Invest 500",
                UUID.randomUUID(),
                "Откройте ИИС"
        );
        RecommendationDto second = new RecommendationDto(
                "Top Saving",
                UUID.randomUUID(),
                "Откройте Копилку"
        );
        when(userRepository.findByUsername("sheron.berge")).thenReturn(List.of(user));
        when(recommendationService.getRecommendations(userId))
                .thenReturn(new RecommendationResponse(userId, List.of(first, second)));

        String response = botMessageService.handleMessage("/recommend sheron.berge");

        assertEquals("""
                Здравствуйте Ernest Sporer
                Новые продукты для вас:
                - Invest 500
                  Откройте ИИС
                - Top Saving
                  Откройте Копилку""", response);
    }

    @Test
    void stripsAtSignFromUsername() {
        UUID userId = UUID.randomUUID();
        UserInfo user = new UserInfo(userId, "sheron.berge", "Ernest", "Sporer");
        when(userRepository.findByUsername("Sheron.Berge")).thenReturn(List.of(user));
        when(recommendationService.getRecommendations(userId))
                .thenReturn(new RecommendationResponse(userId, List.of()));

        String response = botMessageService.handleMessage("/recommend @Sheron.Berge");

        assertTrue(response.startsWith("Здравствуйте Ernest Sporer"));
    }

    @Test
    void returnsNotFoundWhenUserDoesNotExist() {
        when(userRepository.findByUsername("unknown.user")).thenReturn(List.of());

        assertEquals(BotMessageService.NOT_FOUND_MESSAGE,
                botMessageService.handleMessage("/recommend unknown.user"));
        verifyNoInteractions(recommendationService);
    }

    @Test
    void returnsNotFoundWhenSeveralUsersFound() {
        when(userRepository.findByUsername("duplicate.user")).thenReturn(List.of(
                new UserInfo(UUID.randomUUID(), "duplicate.user", "Иван", "Иванов"),
                new UserInfo(UUID.randomUUID(), "duplicate.user", "Пётр", "Петров")
        ));

        assertEquals(BotMessageService.NOT_FOUND_MESSAGE,
                botMessageService.handleMessage("/recommend duplicate.user"));
        verifyNoInteractions(recommendationService);
    }

    @Test
    void showsHeaderAndEmptyListMessageWhenNoRecommendations() {
        UUID userId = UUID.randomUUID();
        UserInfo user = new UserInfo(userId, "sheron.berge", "Ernest", "Sporer");
        when(userRepository.findByUsername("sheron.berge")).thenReturn(List.of(user));
        when(recommendationService.getRecommendations(userId))
                .thenReturn(new RecommendationResponse(userId, List.of()));

        String response = botMessageService.handleMessage("/recommend sheron.berge");

        assertTrue(response.contains("Здравствуйте Ernest Sporer"));
        assertTrue(response.contains("Новые продукты для вас:"));
        assertTrue(response.contains("\n- Пока нет новых предложений"));
    }
}
