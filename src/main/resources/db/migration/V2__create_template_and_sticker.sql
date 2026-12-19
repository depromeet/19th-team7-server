DROP TABLE template_example;

CREATE TABLE template (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(50)  NOT NULL,
    template_mood VARCHAR(50)  NOT NULL,
    template_url  VARCHAR(255) NOT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at    DATETIME     NULL
);

CREATE TABLE sticker (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(50)  NOT NULL,
    sticker_mood VARCHAR(50)  NOT NULL,
    sticker_url  VARCHAR(255) NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at   DATETIME     NULL
);

CREATE TABLE template_sticker (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    template_id BIGINT NOT NULL,
    sticker_id  BIGINT NOT NULL,
    CONSTRAINT fk_template_sticker_template
        FOREIGN KEY (template_id) REFERENCES template (id),
    CONSTRAINT fk_template_sticker_sticker
        FOREIGN KEY (sticker_id) REFERENCES sticker (id)
);

CREATE TABLE location (
    id                  BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    template_sticker_id BIGINT NOT NULL,
    sticker_size        DOUBLE NOT NULL,
    location_x          DOUBLE NOT NULL,
    location_y          DOUBLE NOT NULL,
    location_rotate     DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT uk_location_template_sticker UNIQUE (template_sticker_id),
    CONSTRAINT fk_location_template_sticker
        FOREIGN KEY (template_sticker_id) REFERENCES template_sticker (id)
);
