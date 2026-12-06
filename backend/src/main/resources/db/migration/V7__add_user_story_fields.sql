-- US-08: story points (Fibonacci) and acceptance criteria, held only by user stories.
ALTER TABLE work_item
    ADD COLUMN story_points         SMALLINT,
    ADD COLUMN acceptance_criteria  VARCHAR(4000),
    ADD CONSTRAINT ck_work_item_story_points CHECK (story_points IN (1, 2, 3, 5, 8, 13)),
    ADD CONSTRAINT ck_work_item_story_fields CHECK (
        type = 'USER_STORY' OR (story_points IS NULL AND acceptance_criteria IS NULL)
    );
