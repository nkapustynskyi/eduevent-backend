ALTER TABLE ticket
    ALTER COLUMN allowed_entries DROP NOT NULL,
    ADD COLUMN used_entries INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN version      BIGINT  NOT NULL DEFAULT 0;

ALTER TABLE ticket
    DROP COLUMN identification_number;

ALTER TABLE ticket
    ADD CONSTRAINT ck_ticket_entries
        CHECK (allowed_entries IS NULL OR used_entries <= allowed_entries);
