-- Spot model: game formats, positions per table size, and a tree of spots per format with each spot's strategy.
-- Spots are reference data written only by migrations (db/seed); the application only reads them.

ALTER TABLE positions
    ADD COLUMN table_size INT NOT NULL DEFAULT 6 AFTER name,
    DROP INDEX uk_positions_name,
    ADD CONSTRAINT uk_positions_table_name UNIQUE (table_size, name),
    ADD CONSTRAINT ck_positions_table_size CHECK (table_size IN (6, 9));

-- A game type, a table size and a stack depth. "source" says whether the ranges are approximate starting charts or
-- an accepted solve.
CREATE TABLE formats (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    code       VARCHAR(30)  NOT NULL,
    game_type  VARCHAR(12)  NOT NULL,
    table_size INT          NOT NULL,
    stack_bb   DECIMAL(6, 2) NOT NULL,
    ante_bb    DECIMAL(6, 2) NOT NULL,
    source     VARCHAR(12)  NOT NULL,
    sort_order INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_formats_code UNIQUE (code),
    CONSTRAINT ck_formats_game_type CHECK (game_type IN ('cash', 'tournament')),
    CONSTRAINT ck_formats_table_size CHECK (table_size IN (6, 9)),
    CONSTRAINT ck_formats_source CHECK (source IN ('approximate', 'solved'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- One spot per format and action path ("LJ:F HJ:R2.5 ..."; empty for the first player to act). "strategy" holds
-- 169 arrays in hand-ID order, one value per action in action_order, in tenths of a percent (each hand sums to 1000).
CREATE TABLE spots (
    id                BIGINT                       NOT NULL AUTO_INCREMENT,
    format_id         BIGINT                       NOT NULL,
    path              VARCHAR(500) CHARACTER SET ascii NOT NULL,
    actor_position_id BIGINT                       NOT NULL,
    pot_bb            DECIMAL(7, 2)                NOT NULL,
    to_call_bb        DECIMAL(7, 2)                NOT NULL,
    reach             DOUBLE                       NULL,
    strategy          JSON                         NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_spots_format_path UNIQUE (format_id, path),
    CONSTRAINT fk_spots_format FOREIGN KEY (format_id) REFERENCES formats (id) ON DELETE CASCADE,
    CONSTRAINT fk_spots_actor FOREIGN KEY (actor_position_id) REFERENCES positions (id),
    CONSTRAINT ck_spots_reach CHECK (reach BETWEEN 0 AND 1),
    CONSTRAINT ck_spots_strategy_hands CHECK (JSON_LENGTH(strategy) = 169)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- The choices of the player to act. size_bb is the total the player has put in after the action (null for fold and
-- check). The spot after an action is found by its path, so there is no link column to keep in step.
CREATE TABLE spot_actions (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    spot_id      BIGINT        NOT NULL,
    action_order INT           NOT NULL,
    kind         VARCHAR(10)   NOT NULL,
    size_bb      DECIMAL(7, 2) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_spot_actions_order UNIQUE (spot_id, action_order),
    CONSTRAINT fk_spot_actions_spot FOREIGN KEY (spot_id) REFERENCES spots (id) ON DELETE CASCADE,
    CONSTRAINT ck_spot_actions_kind CHECK (kind IN ('fold', 'check', 'call', 'raise', 'allin'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- The 17 formats. Tournaments use a 1 BB big-blind ante. Formats without spots are shown as "coming soon".
INSERT INTO formats (code, game_type, table_size, stack_bb, ante_bb, source, sort_order) VALUES
    ('cash-6max-100bb', 'cash', 6, 100, 0, 'approximate', 1),
    ('mtt-6max-100bb', 'tournament', 6, 100, 1, 'approximate', 2),
    ('mtt-6max-50bb', 'tournament', 6, 50, 1, 'approximate', 3),
    ('mtt-6max-30bb', 'tournament', 6, 30, 1, 'approximate', 4),
    ('mtt-6max-20bb', 'tournament', 6, 20, 1, 'approximate', 5),
    ('mtt-6max-15bb', 'tournament', 6, 15, 1, 'approximate', 6),
    ('mtt-6max-10bb', 'tournament', 6, 10, 1, 'approximate', 7),
    ('mtt-6max-8bb', 'tournament', 6, 8, 1, 'approximate', 8),
    ('mtt-6max-6bb', 'tournament', 6, 6, 1, 'approximate', 9),
    ('mtt-9max-100bb', 'tournament', 9, 100, 1, 'approximate', 10),
    ('mtt-9max-50bb', 'tournament', 9, 50, 1, 'approximate', 11),
    ('mtt-9max-30bb', 'tournament', 9, 30, 1, 'approximate', 12),
    ('mtt-9max-20bb', 'tournament', 9, 20, 1, 'approximate', 13),
    ('mtt-9max-15bb', 'tournament', 9, 15, 1, 'approximate', 14),
    ('mtt-9max-10bb', 'tournament', 9, 10, 1, 'approximate', 15),
    ('mtt-9max-8bb', 'tournament', 9, 8, 1, 'approximate', 16),
    ('mtt-9max-6bb', 'tournament', 9, 6, 1, 'approximate', 17);
