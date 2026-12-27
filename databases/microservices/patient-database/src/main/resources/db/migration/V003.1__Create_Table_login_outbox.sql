-- Changes of a login that the authentication service has not confirmed yet. One row per person.
-- The id is also the number of the message. person_id has no foreign key: the row outlives a deleted person.
CREATE TABLE `login_outbox`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `person_id`     BIGINT       NOT NULL,
    `action`        VARCHAR(20)  NOT NULL,
    `email`         VARCHAR(255) NULL,
    `password_hash` VARCHAR(60)  NULL,
    `status`        VARCHAR(20)  NOT NULL,
    `error`         VARCHAR(500) NULL,
    `sent_at`       DATETIME     NULL,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `uq_login_outbox_person` (`person_id`),
    INDEX `idx_login_outbox_due` (`status`, `sent_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
