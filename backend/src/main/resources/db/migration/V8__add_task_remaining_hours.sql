-- US-09: remaining hours, required on a task and only on a task (0 to 999.5, half-hour steps).
ALTER TABLE work_item
    ADD COLUMN remaining_hours  NUMERIC(4, 1),
    ADD CONSTRAINT ck_work_item_remaining_hours CHECK (
        remaining_hours >= 0 AND remaining_hours <= 999.5 AND remaining_hours * 2 = trunc(remaining_hours * 2)
    ),
    ADD CONSTRAINT ck_work_item_task_hours CHECK ((type = 'TASK') = (remaining_hours IS NOT NULL));
