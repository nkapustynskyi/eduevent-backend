ALTER TABLE registration
    ADD COLUMN participant_id UUID NOT NULL;

ALTER TABLE registration
    ADD CONSTRAINT fk_registration_on_participant
        FOREIGN KEY (participant_id) REFERENCES application_user (id);

CREATE INDEX idx_registration_participant_id ON registration (participant_id);
