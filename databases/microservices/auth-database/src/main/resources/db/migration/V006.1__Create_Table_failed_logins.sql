-- Emails are stored whether or not they have an account, so the limit does not show which ones do
CREATE TABLE failed_logins
(
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    email     VARCHAR(255) NOT NULL,
    failed_at DATETIME     NOT NULL,
    CONSTRAINT pk_failed_logins PRIMARY KEY (id),
    INDEX idx_failed_logins_email (email, failed_at),
    INDEX idx_failed_logins_failed_at (failed_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
