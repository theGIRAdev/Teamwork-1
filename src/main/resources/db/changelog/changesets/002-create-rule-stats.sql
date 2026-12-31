--liquibase formatted sql

--changeset teamwork:create-rule-stats
CREATE TABLE rule_stats (
    id BIGSERIAL PRIMARY KEY,
    rule_id BIGINT NOT NULL UNIQUE REFERENCES rules (id) ON DELETE CASCADE,
    trigger_count BIGINT NOT NULL DEFAULT 0
);

INSERT INTO rule_stats (rule_id, trigger_count)
SELECT id, 0 FROM rules;
