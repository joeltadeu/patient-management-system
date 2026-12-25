-- The login john.doe@pms.ie (pms-auth) is linked to this row by domain_id = 1
INSERT IGNORE INTO `patient` (`id`, `first_name`, `last_name`, `email`, `date_of_birth`, `address`, `created_at`)
VALUES (1, 'John', 'Doe', 'john.doe@pms.ie', '1980-01-01', '1 Main Street, Dublin', CURRENT_TIMESTAMP);
