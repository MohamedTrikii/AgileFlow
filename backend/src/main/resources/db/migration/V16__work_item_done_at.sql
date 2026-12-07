-- US-22: when a story was accepted, or a task finished, for the burndown (US-23).
-- Set when the item reaches DONE; a Done item never changes again.
ALTER TABLE work_item ADD COLUMN done_at TIMESTAMPTZ;

-- Items already Done before this migration: their last change is when they were done.
UPDATE work_item SET done_at = updated_at WHERE state = 'DONE';
