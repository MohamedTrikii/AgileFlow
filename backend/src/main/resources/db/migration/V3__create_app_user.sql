-- US-01: application users (system roles). Administration screens come with US-02.
CREATE TABLE app_user (
    id             BIGSERIAL     PRIMARY KEY,
    email          VARCHAR(254)  NOT NULL,
    password_hash  VARCHAR(100)  NOT NULL,
    full_name      VARCHAR(120)  NOT NULL,
    role           VARCHAR(20)   NOT NULL,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    CONSTRAINT ck_app_user_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_app_user_role CHECK (role IN ('ADMIN', 'OPERATOR', 'FINANCE'))
);
