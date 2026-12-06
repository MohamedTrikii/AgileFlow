-- US-14: the releases of a project's planning. The table is project_release because RELEASE is an SQL keyword.
-- Overlapping releases are refused by the service, which locks the planning while it checks.
CREATE TABLE project_release (
    id           BIGSERIAL    PRIMARY KEY,
    planning_id  BIGINT       NOT NULL REFERENCES planning (id) ON DELETE CASCADE,
    name         VARCHAR(80)  NOT NULL,
    start_date   DATE         NOT NULL,
    end_date     DATE         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_project_release_dates CHECK (end_date > start_date)
);

CREATE UNIQUE INDEX uk_project_release_planning_name ON project_release (planning_id, lower(name));
CREATE INDEX idx_project_release_planning_start ON project_release (planning_id, start_date);
