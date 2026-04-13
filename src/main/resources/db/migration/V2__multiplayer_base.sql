CREATE TABLE tables (
                        id BIGSERIAL PRIMARY KEY,
                        code VARCHAR(16) NOT NULL UNIQUE,
                        host_user_id BIGINT NOT NULL,
                        status VARCHAR(32) NOT NULL, -- OPEN, IN_GAME, CLOSED
                        max_players INT NOT NULL,
                        created_at TIMESTAMP,
                        updated_at TIMESTAMP
);

CREATE TABLE table_players (
                               id BIGSERIAL PRIMARY KEY,
                               table_id BIGINT NOT NULL,
                               user_id BIGINT NOT NULL,
                               seat_no INT NOT NULL,
                               joined_at TIMESTAMP,
                               left_at TIMESTAMP

);

CREATE UNIQUE INDEX uk_table_user_active
    ON table_players(table_id, user_id)
    WHERE left_at IS NULL;

CREATE UNIQUE INDEX uk_table_seat_active
    ON table_players(table_id, seat_no)
    WHERE left_at IS NULL;

CREATE TABLE rounds (
                        id BIGSERIAL PRIMARY KEY,
                        table_id BIGINT NOT NULL,
                        status VARCHAR(32) NOT NULL, -- WAITING_BETS, IN_PROGRESS, FINISHED
                        dealer_cards_json TEXT,
                        current_turn_user_id BIGINT,
                        started_at TIMESTAMP,
                        finished_at TIMESTAMP
);

CREATE INDEX idx_tables_status ON tables(status);
CREATE INDEX idx_table_players_table_id ON table_players(table_id);
CREATE INDEX idx_rounds_table_id ON rounds(table_id);