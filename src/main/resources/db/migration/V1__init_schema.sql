CREATE TABLE puppy (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Authelia username. Drop the unique constraint to allow several puppies per account.
    owner                 VARCHAR(255) NOT NULL CONSTRAINT uq_puppy_owner UNIQUE,
    name                  VARCHAR(60) NOT NULL,
    birth_date            DATE,
    age_at_arrival_months INTEGER CHECK (age_at_arrival_months BETWEEN 0 AND 240),
    arrival_date          DATE,
    night_streak_goal     INTEGER NOT NULL DEFAULT 7 CHECK (night_streak_goal > 0),
    day_streak_goal       INTEGER NOT NULL DEFAULT 7 CHECK (day_streak_goal > 0),
    CHECK (birth_date IS NOT NULL OR (age_at_arrival_months IS NOT NULL AND arrival_date IS NOT NULL))
);

CREATE TABLE puppy_photo (
    puppy_id     BIGINT PRIMARY KEY REFERENCES puppy (id) ON DELETE CASCADE,
    content_type VARCHAR(50) NOT NULL,
    content      BYTEA NOT NULL
);

CREATE TABLE need (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id    BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    type        VARCHAR(10) NOT NULL CHECK (type IN ('PEE', 'POO')),
    occurred_at TIMESTAMP NOT NULL,
    outdoor     BOOLEAN NOT NULL,
    location    VARCHAR(120),
    note        VARCHAR(500)
);
CREATE INDEX idx_need_puppy_occurred_at ON need (puppy_id, occurred_at);

CREATE TABLE walk (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id         BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    started_at       TIMESTAMP NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 1440),
    location         VARCHAR(120),
    note             VARCHAR(500)
);
CREATE INDEX idx_walk_puppy_started_at ON walk (puppy_id, started_at);

CREATE TABLE command (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id        BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    name            VARCHAR(60) NOT NULL,
    has_achievement BOOLEAN NOT NULL,
    archived        BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE UNIQUE INDEX uq_command_active_name ON command (puppy_id, LOWER(name)) WHERE NOT archived;

CREATE TABLE solitude_step (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    minutes  INTEGER NOT NULL CHECK (minutes BETWEEN 1 AND 1440),
    UNIQUE (puppy_id, minutes)
);

CREATE TABLE exercise_session (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id      BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    command_id    BIGINT REFERENCES command (id) ON DELETE CASCADE,
    alone_minutes INTEGER CHECK (alone_minutes BETWEEN 1 AND 1440),
    success       BOOLEAN NOT NULL,
    occurred_at   TIMESTAMP NOT NULL,
    note          VARCHAR(500),
    CHECK (command_id IS NOT NULL OR alone_minutes IS NOT NULL)
);
CREATE INDEX idx_exercise_puppy_occurred_at ON exercise_session (puppy_id, occurred_at);

CREATE TABLE reminder_settings (
    puppy_id                    BIGINT PRIMARY KEY REFERENCES puppy (id) ON DELETE CASCADE,
    walk_reminder_enabled       BOOLEAN NOT NULL,
    walk_reminder_minutes       INTEGER NOT NULL CHECK (walk_reminder_minutes BETWEEN 0 AND 120),
    meal_reminder_enabled       BOOLEAN NOT NULL,
    solitude_reminder_enabled   BOOLEAN NOT NULL,
    solitude_time               TIME NOT NULL,
    quiet_hours_enabled         BOOLEAN NOT NULL,
    quiet_start                 TIME NOT NULL,
    quiet_end                   TIME NOT NULL
);

CREATE TABLE reminder_walk_time (
    puppy_id BIGINT NOT NULL REFERENCES reminder_settings (puppy_id) ON DELETE CASCADE,
    time     TIME NOT NULL,
    PRIMARY KEY (puppy_id, time)
);

CREATE TABLE reminder_meal_time (
    puppy_id BIGINT NOT NULL REFERENCES reminder_settings (puppy_id) ON DELETE CASCADE,
    time     TIME NOT NULL,
    PRIMARY KEY (puppy_id, time)
);

-- Marks the days whose steps have already been generated from the reminder settings.
CREATE TABLE day_plan (
    puppy_id BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    day      DATE NOT NULL,
    PRIMARY KEY (puppy_id, day)
);

CREATE TABLE day_step (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id     BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    day          DATE NOT NULL,
    -- Generated steps carry a code for the front end to translate; hand-written ones carry a title.
    title_code   VARCHAR(20),
    title        VARCHAR(80),
    category     VARCHAR(10) NOT NULL CHECK (category IN ('MEAL', 'WALK', 'EXERCISE', 'SOLITUDE', 'OTHER')),
    status       VARCHAR(10) NOT NULL CHECK (status IN ('TODO', 'DONE', 'PARTIAL', 'MISSED')),
    planned_time TIME NOT NULL,
    actual_time  TIME,
    location     VARCHAR(120),
    note         VARCHAR(500),
    generated    BOOLEAN NOT NULL,
    CHECK (title_code IS NOT NULL OR title IS NOT NULL)
);
CREATE INDEX idx_day_step_puppy_day ON day_step (puppy_id, day);

CREATE TABLE checklist_item (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    puppy_id BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    label    VARCHAR(160) NOT NULL,
    checked  BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE achievement_unlock (
    puppy_id     BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    code         VARCHAR(30) NOT NULL,
    -- Minutes for ALONE, command id for COMMAND, 0 otherwise.
    reference    BIGINT NOT NULL,
    unlocked_on  DATE NOT NULL,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (puppy_id, code, reference)
);
