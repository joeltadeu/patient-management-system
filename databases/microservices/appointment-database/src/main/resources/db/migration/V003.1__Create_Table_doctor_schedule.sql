-- One row per doctor. Booking locks it, so that two people cannot take the same time together.
CREATE TABLE `doctor_schedule`
(
    `doctor_id` BIGINT NOT NULL,
    PRIMARY KEY (`doctor_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
