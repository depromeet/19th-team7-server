ALTER TABLE sticker
    RENAME COLUMN sticker_mood TO first_sticker_mood,
    ADD COLUMN second_sticker_mood VARCHAR(50) NULL AFTER first_sticker_mood;

-- 기존 스티커는 두 번째 무드 정보가 없으므로 첫 번째 무드와 같은 값으로 채운다.
UPDATE sticker SET second_sticker_mood = first_sticker_mood;

ALTER TABLE sticker MODIFY COLUMN second_sticker_mood VARCHAR(50) NOT NULL;

CREATE TABLE inventory (
    id         BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
    member_id  BIGINT   NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_inventory_member UNIQUE (member_id),
    CONSTRAINT fk_inventory_member
        FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE TABLE inventory_template (
    id           BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
    inventory_id BIGINT   NOT NULL,
    template_id  BIGINT   NOT NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_inventory_template UNIQUE (inventory_id, template_id),
    CONSTRAINT fk_inventory_template_inventory
        FOREIGN KEY (inventory_id) REFERENCES inventory (id),
    CONSTRAINT fk_inventory_template_template
        FOREIGN KEY (template_id) REFERENCES template (id)
);

CREATE TABLE inventory_sticker (
    id           BIGINT   NOT NULL AUTO_INCREMENT PRIMARY KEY,
    inventory_id BIGINT   NOT NULL,
    sticker_id   BIGINT   NOT NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_inventory_sticker UNIQUE (inventory_id, sticker_id),
    CONSTRAINT fk_inventory_sticker_inventory
        FOREIGN KEY (inventory_id) REFERENCES inventory (id),
    CONSTRAINT fk_inventory_sticker_sticker
        FOREIGN KEY (sticker_id) REFERENCES sticker (id)
);
