-- One row per patient. Booking locks it, so that a patient cannot be in two places at the same time.
CREATE TABLE `patient_schedule`
(
    `patient_id` BIGINT NOT NULL,
    PRIMARY KEY (`patient_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;
