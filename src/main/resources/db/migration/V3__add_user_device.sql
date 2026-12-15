CREATE TABLE user_device
(
    id           UUID         NOT NULL,
    created_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at   TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    user_id      UUID         NOT NULL,
    token        VARCHAR(255) NOT NULL,
    last_used_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT pk_user_device PRIMARY KEY (id)
);

ALTER TABLE user_device
    ADD CONSTRAINT uc_user_device_token UNIQUE (token);

ALTER TABLE user_device
    ADD CONSTRAINT FK_USER_DEVICE_ON_USER FOREIGN KEY (user_id) REFERENCES application_user (id);