--liquibase formatted sql

--changeset teamwork:create-rules-schema
CREATE TABLE rules (
    id BIGSERIAL PRIMARY KEY,
    product_name VARCHAR(255) NOT NULL,
    product_id UUID NOT NULL,
    product_text TEXT NOT NULL
);

CREATE TABLE rule_queries (
    id BIGSERIAL PRIMARY KEY,
    rule_id BIGINT NOT NULL REFERENCES rules (id) ON DELETE CASCADE,
    query_order INTEGER NOT NULL,
    query_type VARCHAR(64) NOT NULL,
    negate BOOLEAN NOT NULL
);

CREATE TABLE rule_query_arguments (
    rule_query_id BIGINT NOT NULL REFERENCES rule_queries (id) ON DELETE CASCADE,
    argument_order INTEGER NOT NULL,
    argument VARCHAR(255) NOT NULL,
    PRIMARY KEY (rule_query_id, argument_order)
);
