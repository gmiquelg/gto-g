CREATE TABLE menu (
    id   BIGINT       NOT NULL AUTO_INCREMENT,
    code VARCHAR(50)  NOT NULL,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_menu_code UNIQUE (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE menu_item (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    menu_id    BIGINT       NOT NULL,
    name       VARCHAR(100) NOT NULL,
    route      VARCHAR(255) NOT NULL,
    icon       VARCHAR(50)  NULL,
    sort_order INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_menu_item_menu FOREIGN KEY (menu_id) REFERENCES menu (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE positions (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(10) NOT NULL,
    sort_order INT         NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_positions_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE ranges (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    hero_position_id    BIGINT       NOT NULL,
    villain_position_id BIGINT       NULL,
    situation_type      VARCHAR(30)  NOT NULL,
    description         VARCHAR(255) NULL,
    sort_order          INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ranges_hero_position FOREIGN KEY (hero_position_id) REFERENCES positions (id),
    CONSTRAINT fk_ranges_villain_position FOREIGN KEY (villain_position_id) REFERENCES positions (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE range_actions (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    range_id  BIGINT      NOT NULL,
    hand_id   INT         NOT NULL,
    action    VARCHAR(10) NOT NULL,
    frequency DOUBLE      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_range_actions_range FOREIGN KEY (range_id) REFERENCES ranges (id) ON DELETE CASCADE,
    CONSTRAINT uk_range_actions_hand_action UNIQUE (range_id, hand_id, action),
    CONSTRAINT ck_range_actions_hand_id CHECK (hand_id BETWEEN 1 AND 169),
    CONSTRAINT ck_range_actions_action CHECK (action IN ('raise', 'call', 'fold')),
    CONSTRAINT ck_range_actions_frequency CHECK (frequency BETWEEN 0 AND 100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
