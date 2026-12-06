-- US-11: position of an item among its siblings (same project, same parent; epics share the project root).
ALTER TABLE work_item ADD COLUMN rank INTEGER;

-- Keep the current order: rank the existing items of each sibling group by id, from 0.
UPDATE work_item w
SET rank = ranked.position
FROM (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY project_id, parent_id ORDER BY id) - 1 AS position
    FROM work_item
) ranked
WHERE w.id = ranked.id;

ALTER TABLE work_item
    ALTER COLUMN rank SET NOT NULL,
    ADD CONSTRAINT ck_work_item_rank CHECK (rank >= 0);

CREATE INDEX idx_work_item_siblings ON work_item (project_id, parent_id, rank);
