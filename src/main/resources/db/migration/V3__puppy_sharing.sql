-- A puppy is now shared by several accounts. An account still has at most one puppy, hence the key.
CREATE TABLE puppy_member (
    username  VARCHAR(255) PRIMARY KEY,
    puppy_id  BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    role      VARCHAR(6) NOT NULL CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_puppy_member_puppy ON puppy_member (puppy_id);

INSERT INTO puppy_member (username, puppy_id, role, joined_at)
SELECT owner, id, 'OWNER', LOCALTIMESTAMP FROM puppy;

-- Who recorded each entry. Until now only the owner could, so existing rows are theirs.
ALTER TABLE need ADD COLUMN created_by VARCHAR(255);
ALTER TABLE walk ADD COLUMN created_by VARCHAR(255);
ALTER TABLE exercise_session ADD COLUMN created_by VARCHAR(255);

UPDATE need SET created_by = puppy.owner FROM puppy WHERE puppy.id = need.puppy_id;
UPDATE walk SET created_by = puppy.owner FROM puppy WHERE puppy.id = walk.puppy_id;
UPDATE exercise_session SET created_by = puppy.owner FROM puppy WHERE puppy.id = exercise_session.puppy_id;

ALTER TABLE puppy DROP COLUMN owner;

-- One pending invitation per puppy: a new code replaces the previous one.
CREATE TABLE puppy_invitation (
    puppy_id   BIGINT PRIMARY KEY REFERENCES puppy (id) ON DELETE CASCADE,
    code       VARCHAR(7) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL
);
