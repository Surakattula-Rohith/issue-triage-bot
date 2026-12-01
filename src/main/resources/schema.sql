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

-- The answer key: which issue each duplicate points to, as written by a maintainer.
-- "original" has no foreign key, because it can be a pull request, which isn't in "issues".
CREATE TABLE IF NOT EXISTS duplicate_of (
    number   INTEGER PRIMARY KEY REFERENCES issues (number),
    original INTEGER NOT NULL
);
