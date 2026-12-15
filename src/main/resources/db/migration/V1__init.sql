CREATE SEQUENCE IF NOT EXISTS revinfo_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE application_user
(
    id            UUID         NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    first_name    VARCHAR(255) NOT NULL,
    last_name     VARCHAR(255) NOT NULL,
    photo_url     VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    is_admin      BOOLEAN      NOT NULL,
    is_enabled    BOOLEAN      NOT NULL,
    CONSTRAINT pk_application_user PRIMARY KEY (id)
);

CREATE TABLE attendance_check_session
(
    id            UUID NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_term_id UUID NOT NULL,
    employee_id   UUID NOT NULL,
    start_date    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    end_date      TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_attendance_check_session PRIMARY KEY (id)
);

CREATE TABLE attendance_check_session_ticket_checks
(
    event_term_attendance_check_session_entity_id UUID NOT NULL,
    ticket_checks_id                              UUID NOT NULL
);

CREATE TABLE event
(
    id           UUID         NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_status VARCHAR(255) NOT NULL,
    CONSTRAINT pk_event PRIMARY KEY (id)
);

CREATE TABLE event_tag_entity
(
    id         UUID NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_id   UUID NOT NULL,
    tag_id     UUID NOT NULL,
    CONSTRAINT pk_eventtagentity PRIMARY KEY (id)
);

CREATE TABLE event_term
(
    id                    UUID         NOT NULL,
    created_at            TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at            TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_id              UUID         NOT NULL,
    location              VARCHAR(255) NOT NULL,
    start_date            TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    end_date              TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    seat_limit            INTEGER      NOT NULL,
    registration_end_date TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_event_term PRIMARY KEY (id)
);

CREATE TABLE notification
(
    id         UUID         NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    title      VARCHAR(255) NOT NULL,
    content    VARCHAR(255) NOT NULL,
    CONSTRAINT pk_notification PRIMARY KEY (id)
);

CREATE TABLE password_reset_token
(
    id         UUID NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id    UUID,
    CONSTRAINT pk_password_reset_token PRIMARY KEY (id)
);

CREATE TABLE refresh_token
(
    id         UUID NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id    UUID,
    CONSTRAINT pk_refresh_token PRIMARY KEY (id)
);

CREATE TABLE registration
(
    id                  UUID         NOT NULL,
    created_at          TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at          TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_term_id       UUID         NOT NULL,
    registration_status VARCHAR(255) NOT NULL,
    ticket_id           UUID,
    reserved_at         TIMESTAMP(6) WITHOUT TIME ZONE,
    paid_at             TIMESTAMP(6) WITHOUT TIME ZONE,
    CONSTRAINT pk_registration PRIMARY KEY (id)
);

CREATE TABLE revchanges
(
    rev        BIGINT NOT NULL,
    entityname VARCHAR(255)
);

CREATE TABLE revinfo
(
    rev      BIGINT NOT NULL,
    revtstmp BIGINT,
    CONSTRAINT pk_revinfo PRIMARY KEY (rev)
);

CREATE TABLE schedule_entry
(
    id             UUID         NOT NULL,
    created_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_term_id  UUID         NOT NULL,
    start_datetime TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    end_datetime   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    activity_name  VARCHAR(255) NOT NULL,
    CONSTRAINT pk_schedule_entry PRIMARY KEY (id)
);

CREATE TABLE tag
(
    id         UUID         NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    name       VARCHAR(255) NOT NULL,
    CONSTRAINT pk_tag PRIMARY KEY (id)
);

CREATE TABLE ticket
(
    id                    UUID         NOT NULL,
    created_at            TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at            TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    allowed_entries       INTEGER      NOT NULL,
    identification_number INTEGER      NOT NULL,
    type_name             VARCHAR(255) NOT NULL,
    price                 FLOAT        NOT NULL,
    CONSTRAINT pk_ticket PRIMARY KEY (id)
);

CREATE TABLE ticket_check
(
    id                                     UUID         NOT NULL,
    created_at                             TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at                             TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_term_attendance_check_session_id UUID         NOT NULL,
    check_state                            VARCHAR(255) NOT NULL,
    ticket_id                              UUID         NOT NULL,
    CONSTRAINT pk_ticket_check PRIMARY KEY (id)
);

CREATE TABLE ticket_type
(
    id            UUID         NOT NULL,
    created_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    event_term_id UUID         NOT NULL,
    name          VARCHAR(255) NOT NULL,
    price         FLOAT        NOT NULL,
    is_available  BOOLEAN      NOT NULL,
    CONSTRAINT pk_ticket_type PRIMARY KEY (id)
);

CREATE TABLE user_notification
(
    id              UUID         NOT NULL,
    created_at      TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at      TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id         UUID         NOT NULL,
    notification_id UUID         NOT NULL,
    status          VARCHAR(255) NOT NULL,
    CONSTRAINT pk_user_notification PRIMARY KEY (id)
);

CREATE TABLE user_role_in_event
(
    id         UUID NOT NULL,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id    UUID NOT NULL,
    event_id   UUID NOT NULL,
    CONSTRAINT pk_user_role_in_event PRIMARY KEY (id)
);

ALTER TABLE attendance_check_session_ticket_checks
    ADD CONSTRAINT uc_attendance_check_session_ticket_checks_ticketchecks UNIQUE (ticket_checks_id);

ALTER TABLE attendance_check_session
    ADD CONSTRAINT FK_ATTENDANCE_CHECK_SESSION_ON_EMPLOYEE FOREIGN KEY (employee_id) REFERENCES application_user (id);

ALTER TABLE attendance_check_session
    ADD CONSTRAINT FK_ATTENDANCE_CHECK_SESSION_ON_EVENTTERM FOREIGN KEY (event_term_id) REFERENCES event_term (id);

ALTER TABLE event_tag_entity
    ADD CONSTRAINT FK_EVENTTAGENTITY_ON_EVENT FOREIGN KEY (event_id) REFERENCES event (id);

ALTER TABLE event_tag_entity
    ADD CONSTRAINT FK_EVENTTAGENTITY_ON_TAG FOREIGN KEY (tag_id) REFERENCES tag (id);

ALTER TABLE event_term
    ADD CONSTRAINT FK_EVENT_TERM_ON_EVENT FOREIGN KEY (event_id) REFERENCES event (id);

ALTER TABLE password_reset_token
    ADD CONSTRAINT FK_PASSWORD_RESET_TOKEN_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id);

ALTER TABLE refresh_token
    ADD CONSTRAINT FK_REFRESH_TOKEN_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id);

ALTER TABLE registration
    ADD CONSTRAINT FK_REGISTRATION_ON_EVENTTERM FOREIGN KEY (event_term_id) REFERENCES event_term (id);

ALTER TABLE registration
    ADD CONSTRAINT FK_REGISTRATION_ON_TICKET FOREIGN KEY (ticket_id) REFERENCES ticket (id);

ALTER TABLE schedule_entry
    ADD CONSTRAINT FK_SCHEDULE_ENTRY_ON_EVENTTERM FOREIGN KEY (event_term_id) REFERENCES event_term (id);

ALTER TABLE ticket_check
    ADD CONSTRAINT FK_TICKET_CHECK_ON_EVENTTERMATTENDANCECHECKSESSION FOREIGN KEY (event_term_attendance_check_session_id) REFERENCES attendance_check_session (id);

ALTER TABLE ticket_check
    ADD CONSTRAINT FK_TICKET_CHECK_ON_TICKET FOREIGN KEY (ticket_id) REFERENCES ticket (id);

ALTER TABLE ticket_type
    ADD CONSTRAINT FK_TICKET_TYPE_ON_EVENTTERM FOREIGN KEY (event_term_id) REFERENCES event_term (id);

ALTER TABLE user_notification
    ADD CONSTRAINT FK_USER_NOTIFICATION_ON_NOTIFICATION FOREIGN KEY (notification_id) REFERENCES notification (id);

ALTER TABLE user_notification
    ADD CONSTRAINT FK_USER_NOTIFICATION_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id);

ALTER TABLE user_role_in_event
    ADD CONSTRAINT FK_USER_ROLE_IN_EVENT_ON_EVENT FOREIGN KEY (event_id) REFERENCES event (id);

ALTER TABLE user_role_in_event
    ADD CONSTRAINT FK_USER_ROLE_IN_EVENT_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id);

ALTER TABLE attendance_check_session_ticket_checks
    ADD CONSTRAINT fk_attchesesticche_on_eventtermattendancechecksessionentity FOREIGN KEY (event_term_attendance_check_session_entity_id) REFERENCES attendance_check_session (id);

ALTER TABLE attendance_check_session_ticket_checks
    ADD CONSTRAINT fk_attchesesticche_on_ticket_check_entity FOREIGN KEY (ticket_checks_id) REFERENCES ticket_check (id);

ALTER TABLE revchanges
    ADD CONSTRAINT fk_revchanges_on_default_tracking_modified_entities_changelog FOREIGN KEY (rev) REFERENCES revinfo (rev);