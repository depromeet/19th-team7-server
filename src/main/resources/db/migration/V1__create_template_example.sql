CREATE TABLE template_example (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    template_key VARCHAR(50)  NULL,
    image_url    VARCHAR(255) NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at   DATETIME     NULL,
    PRIMARY KEY (id)
);
