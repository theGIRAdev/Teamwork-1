package ru.skypro.recommendation.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.skypro.recommendation.dto.UserInfo;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findsUserByUsernameIgnoringCase() {
        List<UserInfo> users = userRepository.findByUsername("SHERON.BERGE");

        assertEquals(1, users.size());
        UserInfo user = users.get(0);
        assertNotNull(user.id());
        assertEquals("sheron.berge", user.username());
        assertEquals("Ernest", user.firstName());
        assertEquals("Sporer", user.lastName());
    }
}
