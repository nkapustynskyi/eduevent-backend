ALTER TABLE application_user
    ADD role VARCHAR(255);

UPDATE application_user
SET role = CASE WHEN is_admin THEN 'ADMIN' ELSE 'UNIT' END;

ALTER TABLE application_user
    ALTER COLUMN role SET NOT NULL;

ALTER TABLE application_user
    DROP COLUMN is_admin;

ALTER TABLE password_reset_token
    ADD token       VARCHAR(255)                   NOT NULL,
    ADD expiry_date TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    ADD used        BOOLEAN                        NOT NULL;

ALTER TABLE refresh_token
    ADD token       VARCHAR(255)                   NOT NULL,
    ADD expiry_date TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    ADD is_revoked  BOOLEAN                        NOT NULL;
