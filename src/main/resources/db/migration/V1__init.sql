CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       username VARCHAR(255) NOT NULL UNIQUE,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       role VARCHAR(16),
                       created_at TIMESTAMP,
                       updated_at TIMESTAMP
);

CREATE TABLE games (
                       id BIGSERIAL PRIMARY KEY,
                       user_id BIGINT NOT NULL,
                       status VARCHAR(32) NOT NULL,
                       result VARCHAR(32),
                       state_json TEXT,
                       created_at TIMESTAMP,
                       updated_at TIMESTAMP
);

CREATE INDEX idx_games_user_id ON games(user_id);