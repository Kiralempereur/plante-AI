-- Daily usage counters used for per-user and global quotas.
CREATE TABLE IF NOT EXISTS usage (
  day     TEXT    NOT NULL,  -- UTC date, YYYY-MM-DD
  subject TEXT    NOT NULL,  -- Firebase uid, or '*' for the global counter
  bucket  TEXT    NOT NULL,  -- 'gemini' | 'plantnet'
  n       INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (day, subject, bucket)
);
