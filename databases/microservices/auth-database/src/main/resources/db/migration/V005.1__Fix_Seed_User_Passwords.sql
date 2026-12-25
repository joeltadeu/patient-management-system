-- The hashes seeded by V002.2 do not match the passwords documented there.
-- Only untouched seed rows are updated.
UPDATE users
SET password_hash = '$2a$12$0.BgqOq49GFrMFePtOt9eOSzUYtpY1nEuO.TvpoeZja3dMTwO5Dum'
WHERE email = 'admin@pms.ie'
  AND password_hash = '$2a$12$RV2kJZDxhksjRWMDZJHbNOQF5pjgXQ9X9rTflGl7CrJMp5A9n0hGG';

UPDATE users
SET password_hash = '$2a$12$TxllzzBPydjxpe2el5LtJeRfqQhggXwtIzR6DH9ltzI7Dg9Z9KmNe'
WHERE email = 'dr.smith@pms.ie'
  AND password_hash = '$2a$12$XtSuMK8k3bCyqQ6lW8fYhOJ0mOiMVvVlGqB8Z7pRXeAAyXEOhnZrC';

UPDATE users
SET password_hash = '$2a$12$orbJIDy/vPVeUIMaAcivX.DssN//AyAsiBI.nK/vwrqPX5c5FhY4W'
WHERE email = 'john.doe@pms.ie'
  AND password_hash = '$2a$12$L9kP2YtVqB3mNxJ8dFgHuOEwZs4iKlRvXcA7nWM6eTbCpQjYaDIK.';
