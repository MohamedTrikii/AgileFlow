-- US-17: at most one active sprint per project (its planning). The service checks it first, under the planning's
-- lock, to answer with the name of the active sprint; this index is the last line of defence.
CREATE UNIQUE INDEX uk_sprint_one_active ON sprint (planning_id) WHERE state = 'ACTIVE';
