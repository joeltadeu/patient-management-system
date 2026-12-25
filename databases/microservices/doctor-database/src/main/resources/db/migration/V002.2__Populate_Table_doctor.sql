-- The login dr.smith@pms.ie (pms-auth) is linked to this row by domain_id = 1
INSERT IGNORE INTO `doctor` (`id`, `speciality_id`, `first_name`, `last_name`, `title`, `email`, `phone`, `department`)
VALUES (1, (SELECT `id` FROM `speciality` WHERE `description` = 'Primary Care'), 'John', 'Smith', 'Dr.', 'dr.smith@pms.ie',
        '898-538-0100', 'Primary Care');
