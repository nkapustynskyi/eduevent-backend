ALTER TABLE event
    ADD COLUMN name        VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN description TEXT;

ALTER TABLE event
    ALTER COLUMN name DROP DEFAULT;

ALTER TABLE event_term
    ADD COLUMN name        VARCHAR(255) NOT NULL DEFAULT '',
    ADD COLUMN description TEXT;

ALTER TABLE event_term
    ALTER COLUMN name DROP DEFAULT;

CREATE INDEX idx_event_term_event_id ON event_term (event_id);

CREATE INDEX idx_ticket_type_event_term_id ON ticket_type (event_term_id);

ALTER TABLE user_role_in_event
    ADD COLUMN role VARCHAR(255) NOT NULL DEFAULT 'EMPLOYEE';

ALTER TABLE user_role_in_event
    ALTER COLUMN role DROP DEFAULT;

ALTER TABLE user_role_in_event
    ADD CONSTRAINT uc_user_role_in_event_user_event_role UNIQUE (user_id, event_id, role);

CREATE INDEX idx_user_role_in_event_event_id ON user_role_in_event (event_id);
CREATE INDEX idx_user_role_in_event_user_id ON user_role_in_event (user_id);

CREATE UNIQUE INDEX uc_tag_name_lower ON tag (LOWER(name));

ALTER TABLE event_tag_entity
    ADD CONSTRAINT uc_event_tag_event_tag UNIQUE (event_id, tag_id);
