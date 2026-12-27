-- The last message about each person, to recognise one that comes again or too late
CREATE TABLE login_commands
(
    role       VARCHAR(30) NOT NULL,
    person_id  BIGINT      NOT NULL,
    command_id BIGINT      NOT NULL,
    CONSTRAINT pk_login_commands PRIMARY KEY (role, person_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
