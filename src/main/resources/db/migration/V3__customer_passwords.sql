-- Nullable to support an explicit migration path for legacy customer rows.
-- New customers created through /api/auth/register always receive a BCrypt hash.
ALTER TABLE customers ADD COLUMN password_hash VARCHAR(100) NULL;
