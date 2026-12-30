package ru.skypro.recommendation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.skypro.recommendation.entity.RuleEntity;

import java.util.List;
import java.util.UUID;

public interface RuleRepository extends JpaRepository<RuleEntity, Long> {

    List<RuleEntity> findByProductId(UUID productId);
}
