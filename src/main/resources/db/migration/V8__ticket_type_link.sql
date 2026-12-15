ALTER TABLE ticket
    ADD COLUMN ticket_type_id UUID;

ALTER TABLE ticket
    ADD CONSTRAINT fk_ticket_on_ticket_type
        FOREIGN KEY (ticket_type_id) REFERENCES ticket_type (id);

CREATE INDEX idx_ticket_ticket_type_id ON ticket (ticket_type_id);
