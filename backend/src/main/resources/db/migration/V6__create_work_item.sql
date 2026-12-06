-- US-07: one table for every backlog item (epic, feature, user story, task); US-10 rules apply to parent_id.
CREATE TABLE work_item (
    id           BIGSERIAL      PRIMARY KEY,
    project_id   BIGINT         NOT NULL REFERENCES project (id) ON DELETE CASCADE,
    parent_id    BIGINT         REFERENCES work_item (id) ON DELETE CASCADE,
    type         VARCHAR(20)    NOT NULL,
    title        VARCHAR(200)   NOT NULL,
    description  VARCHAR(4000),
    priority     VARCHAR(10)    NOT NULL,
    state        VARCHAR(20)    NOT NULL DEFAULT 'NEW',
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_work_item_type CHECK (type IN ('EPIC', 'FEATURE', 'USER_STORY', 'TASK')),
    CONSTRAINT ck_work_item_priority CHECK (priority IN ('MUST', 'SHOULD', 'COULD', 'WONT')),
    CONSTRAINT ck_work_item_state CHECK (state IN ('NEW')),
    CONSTRAINT ck_work_item_epic_root CHECK ((type = 'EPIC') = (parent_id IS NULL))
);

CREATE INDEX idx_work_item_project ON work_item (project_id);
CREATE INDEX idx_work_item_parent ON work_item (parent_id);
