-- US-05: a project belongs to one team and owns exactly one planning (releases and sprints, US-14+).
CREATE TABLE project (
    id           BIGSERIAL     PRIMARY KEY,
    name         VARCHAR(120)  NOT NULL,
    project_key  VARCHAR(10)   NOT NULL,
    description  VARCHAR(2000),
    status       VARCHAR(20)   NOT NULL DEFAULT 'PLANNED',
    start_date   DATE,
    end_date     DATE,
    team_id      BIGINT        NOT NULL REFERENCES team (id) ON DELETE RESTRICT,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_project_key UNIQUE (project_key),
    CONSTRAINT ck_project_key_format CHECK (project_key ~ '^[A-Z][A-Z0-9]{1,9}$'),
    CONSTRAINT ck_project_status CHECK (status IN ('PLANNED', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED')),
    CONSTRAINT ck_project_dates CHECK (start_date IS NULL OR end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_project_team ON project (team_id);
CREATE INDEX idx_project_status ON project (status);

CREATE TABLE planning (
    id          BIGSERIAL    PRIMARY KEY,
    project_id  BIGINT       NOT NULL REFERENCES project (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_planning_project UNIQUE (project_id)
);
