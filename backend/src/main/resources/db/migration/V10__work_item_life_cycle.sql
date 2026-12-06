-- US-13: every state of the life cycle, and which types take which states.
ALTER TABLE work_item DROP CONSTRAINT ck_work_item_state;

ALTER TABLE work_item
    ADD CONSTRAINT ck_work_item_state CHECK (
        state IN ('NEW', 'READY', 'TO_DO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE')
    ),
    -- Epics and features stay NEW; a task is never READY (it follows its story into a sprint).
    ADD CONSTRAINT ck_work_item_state_by_type CHECK (
        (type IN ('EPIC', 'FEATURE') AND state = 'NEW')
        OR type = 'USER_STORY'
        OR (type = 'TASK' AND state <> 'READY')
    ),
    -- Definition of Ready: from READY on, a story has at most 8 points and its acceptance criteria.
    ADD CONSTRAINT ck_work_item_definition_of_ready CHECK (
        type <> 'USER_STORY' OR state = 'NEW'
        OR (story_points IS NOT NULL AND story_points <= 8 AND acceptance_criteria IS NOT NULL)
    );
