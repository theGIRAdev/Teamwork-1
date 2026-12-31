package ru.skypro.recommendation.bot;

import org.springframework.stereotype.Service;
import ru.skypro.recommendation.dto.RecommendationDto;
import ru.skypro.recommendation.dto.UserInfo;
import ru.skypro.recommendation.repository.UserRepository;
import ru.skypro.recommendation.service.RecommendationService;

import java.util.List;

@Service
public class BotMessageService {

    static final String NOT_FOUND_MESSAGE = "Пользователь не найден";
    private static final String HELP_MESSAGE = """
            Здравствуйте! Я бот банка «Стар».
            Я помогу подобрать банковские продукты.
            Доступная команда:
            /recommend username — получить персональные рекомендации.
            Вместо username укажите имя пользователя в системе банка.
            """.strip();

    private final UserRepository userRepository;
    private final RecommendationService recommendationService;

    public BotMessageService(
            UserRepository userRepository,
            RecommendationService recommendationService) {
        this.userRepository = userRepository;
        this.recommendationService = recommendationService;
    }

    public String handleMessage(String messageText) {
        if (messageText == null) {
            return HELP_MESSAGE;
        }

        String text = messageText.trim();
        if (text.isEmpty()) {
            return HELP_MESSAGE;
        }

        String[] parts = text.split("\\s+", 2);
        String command = parts[0];
        if (!command.equals("/recommend") && !command.startsWith("/recommend@")) {
            return HELP_MESSAGE;
        }
        if (parts.length < 2 || parts[1].isBlank()) {
            return HELP_MESSAGE;
        }

        String username = parts[1].trim();
        if (username.startsWith("@")) {
            username = username.substring(1);
        }
        if (username.isBlank()) {
            return HELP_MESSAGE;
        }

        List<UserInfo> users = userRepository.findByUsername(username);
        if (users.size() != 1) {
            return NOT_FOUND_MESSAGE;
        }

        UserInfo user = users.get(0);
        List<RecommendationDto> recommendations = recommendationService
                .getRecommendations(user.id())
                .recommendations();
        return formatRecommendations(user, recommendations);
    }

    private String formatRecommendations(UserInfo user, List<RecommendationDto> recommendations) {
        StringBuilder message = new StringBuilder();
        message.append("Здравствуйте ")
                .append(user.firstName())
                .append(' ')
                .append(user.lastName())
                .append('\n')
                .append("Новые продукты для вас:");

        if (recommendations.isEmpty()) {
            message.append("\n- Пока нет новых предложений");
            return message.toString();
        }

        for (RecommendationDto recommendation : recommendations) {
            message.append("\n- ").append(recommendation.name());
            appendDescription(message, recommendation.text());
        }
        return message.toString();
    }

    private void appendDescription(StringBuilder message, String description) {
        if (description == null || description.isBlank()) {
            return;
        }
        for (String line : description.strip().split("\\R")) {
            if (!line.isBlank()) {
                message.append("\n  ").append(line.trim());
            }
        }
    }
}
