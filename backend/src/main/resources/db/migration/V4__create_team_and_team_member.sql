-- US-03 & US-04: teams and team members with project roles.
CREATE TABLE team (
    id          BIGSERIAL     PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_team_name UNIQUE (name)
);

CREATE UNIQUE INDEX uk_team_name_lower ON team (lower(name));

CREATE TABLE team_member (
    id            BIGSERIAL    PRIMARY KEY,
    team_id       BIGINT       NOT NULL REFERENCES team (id) ON DELETE CASCADE,
    user_id       BIGINT       NOT NULL REFERENCES app_user (id) ON DELETE RESTRICT,
    project_role  VARCHAR(30)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_team_member_team_user UNIQUE (team_id, user_id),
    CONSTRAINT ck_team_member_role CHECK (
        project_role IN ('PROJECT_MANAGER', 'PRODUCT_OWNER', 'TEAM_LEAD', 'DEVELOPER')
    )
);

-- Enforce at most one PROJECT_MANAGER, one PRODUCT_OWNER and one TEAM_LEAD per team at DB level.
CREATE UNIQUE INDEX uk_team_member_singleton_role
    ON team_member (team_id, project_role)
    WHERE project_role IN ('PROJECT_MANAGER', 'PRODUCT_OWNER', 'TEAM_LEAD');
