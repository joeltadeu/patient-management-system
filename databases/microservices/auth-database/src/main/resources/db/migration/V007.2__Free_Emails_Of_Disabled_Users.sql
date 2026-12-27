-- A login is only disabled when its person was deleted or got another one. Its email can be used again.
UPDATE users
SET email = CONCAT('deleted-', id, '@deleted.invalid')
WHERE enabled = FALSE;
