-- Runs at every startup; IF NOT EXISTS makes it safe to run again.
CREATE TABLE IF NOT EXISTS issues (
    number     INTEGER     PRIMARY KEY,
    title      TEXT        NOT NULL,
    body       TEXT,
    state      TEXT        NOT NULL,
    labels     TEXT[]      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    html_url   TEXT        NOT NULL
);

-- Full-text search: each issue's words, reduced to their stems ("failing" -> "fail"), with common
-- words like "the" dropped. Title words weigh more (A) than body words (B). PostgreSQL keeps the
-- column up to date by itself, and the GIN index makes searching 44K issues fast.
ALTER TABLE issues ADD COLUMN IF NOT EXISTS search tsvector GENERATED ALWAYS AS (
    setweight(to_tsvector('english', title), 'A') ||
    setweight(to_tsvector('english', coalesce(body, '')), 'B')) STORED;
CREATE INDEX IF NOT EXISTS issues_search_idx ON issues USING gin (search);

-- The answer key: which issue each duplicate points to, as written by a maintainer.
-- "original" has no foreign key, because it can be a pull request, which isn't in "issues".
CREATE TABLE IF NOT EXISTS duplicate_of (
    number   INTEGER PRIMARY KEY REFERENCES issues (number),
    original INTEGER NOT NULL
);
