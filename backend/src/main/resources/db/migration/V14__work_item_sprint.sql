-- US-16: the sprint an item is planned in. A story is planned, its tasks follow it; an item is in a sprint exactly
-- when its state is past READY. That the sprint belongs to the item's project is checked by the server.
ALTER TABLE work_item
    ADD COLUMN sprint_id BIGINT REFERENCES sprint (id),
    ADD CONSTRAINT ck_work_item_sprint_state CHECK ((sprint_id IS NULL) = (state IN ('NEW', 'READY')));

CREATE INDEX idx_work_item_sprint ON work_item (sprint_id);
