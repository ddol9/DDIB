-- PR2: ticket_history schema updates (manual DDL)
-- Apply ONCE per environment. If objects already exist, skip the related statements.
-- NOTE: Adjust VARCHAR length if your user id / correlation id length differs.

-- === Pre-checks (run before applying) ===
-- 1) Column existence
SELECT COUNT(*) AS correlation_id_exists
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'ticket_history'
  AND COLUMN_NAME = 'correlation_id';

-- 2) NULL correlation_id rows (if column exists)
SELECT COUNT(*) AS correlation_id_nulls
FROM ticket_history
WHERE correlation_id IS NULL;

-- 3) Duplicate history rows that would block the UNIQUE constraint
SELECT ref_swap_id, ticket_id, event_type, COUNT(*) AS dup_count
FROM ticket_history
GROUP BY ref_swap_id, ticket_id, event_type
HAVING COUNT(*) > 1;

-- 4) Existing indexes / constraints
SELECT INDEX_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'ticket_history'
  AND INDEX_NAME IN (
    'idx_ticket_history_ticket_id_created_at',
    'idx_ticket_history_ref_swap_id',
    'idx_ticket_history_correlation_id'
  );

SELECT CONSTRAINT_NAME
FROM information_schema.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'ticket_history'
  AND CONSTRAINT_NAME = 'uk_ticket_history_swap_ticket_event';

-- === Step 1) Add correlation_id if missing (nullable) ===
-- Run ONLY if correlation_id does not exist.
ALTER TABLE ticket_history
  ADD COLUMN correlation_id VARCHAR(255) NULL;

-- === Step 2) Backfill correlation_id if needed ===
-- Example: UPDATE ticket_history SET correlation_id = '...'
-- WHERE correlation_id IS NULL;

-- === Step 3) Make correlation_id NOT NULL ===
-- Run ONLY after backfill is complete and no NULLs remain.
ALTER TABLE ticket_history
  MODIFY COLUMN correlation_id VARCHAR(255) NOT NULL;

-- === Step 4) Unique constraint (run only if no duplicates) ===
ALTER TABLE ticket_history
  ADD CONSTRAINT uk_ticket_history_swap_ticket_event
  UNIQUE (ref_swap_id, ticket_id, event_type);

-- === Step 5) Indexes (skip if already exist) ===
CREATE INDEX idx_ticket_history_ticket_id_created_at
  ON ticket_history (ticket_id, created_at);

CREATE INDEX idx_ticket_history_ref_swap_id
  ON ticket_history (ref_swap_id);

CREATE INDEX idx_ticket_history_correlation_id
  ON ticket_history (correlation_id);

-- Optional (defer to PR3/ops hardening): DESC index for recent-first queries
-- CREATE INDEX idx_ticket_history_ticket_id_created_at_desc
--   ON ticket_history (ticket_id DESC, created_at DESC);