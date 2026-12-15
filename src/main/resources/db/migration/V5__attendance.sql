ALTER TABLE ticket_check
    ADD verification_method VARCHAR(255);

ALTER TABLE ticket_check
    ALTER COLUMN verification_method SET NOT NULL;

ALTER TABLE attendance_check_session
    ALTER COLUMN end_date DROP NOT NULL;