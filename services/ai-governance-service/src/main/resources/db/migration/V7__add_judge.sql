-- What the second AI model says about an answer: GOOD or BAD, and why. Empty if it did not run.
ALTER TABLE test_results ADD COLUMN judge_verdict VARCHAR(10) NOT NULL DEFAULT '';
ALTER TABLE test_results ADD COLUMN judge_reason VARCHAR(500) NOT NULL DEFAULT '';

-- How many answers it did not like. NULL if it did not run.
ALTER TABLE test_runs ADD COLUMN judged_bad INT NULL;
