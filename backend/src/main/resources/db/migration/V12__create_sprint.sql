-- US-15: the sprints of a release. A sprint also names its planning, tied to its release's planning by a composite
-- foreign key, so that sprint names are unique in the whole project. Overlapping sprints are refused by the service,
-- which locks the planning while it checks, as for releases.
ALTER TABLE project_release ADD CONSTRAINT uk_project_release_id_planning UNIQUE (id, planning_id);

CREATE TABLE sprint (
    id           BIGSERIAL     PRIMARY KEY,
    release_id   BIGINT        NOT NULL,
    planning_id  BIGINT        NOT NULL,
    name         VARCHAR(80)   NOT NULL,
    goal         VARCHAR(500),
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    capacity     INTEGER       NOT NULL,
    state        VARCHAR(20)   NOT NULL DEFAULT 'PLANNED',
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_sprint_release FOREIGN KEY (release_id, planning_id)
        REFERENCES project_release (id, planning_id) ON DELETE CASCADE,
    CONSTRAINT ck_sprint_dates CHECK (end_date > start_date AND end_date - start_date < 28),
    CONSTRAINT ck_sprint_capacity CHECK (capacity BETWEEN 1 AND 999),
    CONSTRAINT ck_sprint_state CHECK (state IN ('PLANNED', 'ACTIVE', 'CLOSED'))
);

CREATE UNIQUE INDEX uk_sprint_planning_name ON sprint (planning_id, lower(name));
CREATE INDEX idx_sprint_planning_start ON sprint (planning_id, start_date);
CREATE INDEX idx_sprint_release ON sprint (release_id);
