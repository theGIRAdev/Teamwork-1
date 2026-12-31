package ru.skypro.recommendation.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.skypro.recommendation.dto.UserInfo;

import java.util.List;
import java.util.UUID;

@Repository
public class UserRepository {

    private static final String FIND_BY_USERNAME_SQL = """
            SELECT id, username, first_name, last_name
            FROM users
            WHERE LOWER(username) = LOWER(?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<UserInfo> findByUsername(String username) {
        return jdbcTemplate.query(
                FIND_BY_USERNAME_SQL,
                (rs, rowNum) -> new UserInfo(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("username"),
                        rs.getString("first_name"),
                        rs.getString("last_name")
                ),
                username
        );
    }
}
