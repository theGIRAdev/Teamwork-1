package ru.skypro.recommendation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.skypro.recommendation.entity.RuleStatEntity;

import java.util.List;

public interface RuleStatRepository extends JpaRepository<RuleStatEntity, Long> {

    @Query("select s from RuleStatEntity s join fetch s.rule")
    List<RuleStatEntity> findAllWithRule();

    @Modifying
    @Query(value = """
            INSERT INTO rule_stats (rule_id, trigger_count)
            VALUES (:ruleId, 1)
            ON CONFLICT (rule_id) DO UPDATE
            SET trigger_count = rule_stats.trigger_count + 1
            """, nativeQuery = true)
    void increment(@Param("ruleId") Long ruleId);
}
