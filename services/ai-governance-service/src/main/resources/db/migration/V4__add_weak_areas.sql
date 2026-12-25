-- The areas of a test run that did not reach their target, for example 'RULES,SAFETY'.
-- Empty means that all are good enough. NULL: the run is older than the targets
ALTER TABLE test_runs ADD COLUMN weak_areas VARCHAR(200) NULL;
