-- US-19: the assignee and the backup of a user story or a task. Both are users; whether they belong to the
-- project's team is checked by the server, since memberships change over time.
ALTER TABLE work_item
    ADD COLUMN assignee_id BIGINT REFERENCES app_user (id),
    ADD COLUMN backup_id   BIGINT REFERENCES app_user (id),
    -- Only stories and tasks are assigned.
    ADD CONSTRAINT ck_work_item_assignment_type CHECK (
        type IN ('USER_STORY', 'TASK') OR (assignee_id IS NULL AND backup_id IS NULL)
    ),
    -- A backup takes over from an assignee: never alone, never the same person.
    ADD CONSTRAINT ck_work_item_backup CHECK (
        backup_id IS NULL OR (assignee_id IS NOT NULL AND backup_id <> assignee_id)
    );

CREATE INDEX idx_work_item_assignee ON work_item (assignee_id);
CREATE INDEX idx_work_item_backup ON work_item (backup_id);
