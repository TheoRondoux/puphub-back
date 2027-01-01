-- One row per subscribed browser; an account may have several.
CREATE TABLE push_subscription (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    endpoint   VARCHAR(2048) NOT NULL CONSTRAINT uq_push_subscription_endpoint UNIQUE,
    p256dh     VARCHAR(100) NOT NULL,
    auth       VARCHAR(40) NOT NULL,
    -- Leaving or being removed from a puppy ends the membership, and with it the notifications.
    username   VARCHAR(255) NOT NULL REFERENCES puppy_member (username) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX idx_push_subscription_username ON push_subscription (username);

-- Reminders already taken care of, so that none is sent twice. Keyed by what is reminded rather than by step:
-- a settings change recreates the steps.
CREATE TABLE sent_reminder (
    puppy_id   BIGINT NOT NULL REFERENCES puppy (id) ON DELETE CASCADE,
    category   VARCHAR(10) NOT NULL,
    planned_at TIMESTAMP NOT NULL,
    PRIMARY KEY (puppy_id, category, planned_at)
);

-- The switches of the reminders move from the puppy to each account, which starts with what its puppy had.
-- On the membership rather than on the subscription, so that they hold for all devices.
ALTER TABLE puppy_member
    ADD COLUMN walk_reminder_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN meal_reminder_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN solitude_reminder_enabled BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE puppy_member
SET walk_reminder_enabled     = settings.walk_reminder_enabled,
    meal_reminder_enabled     = settings.meal_reminder_enabled,
    solitude_reminder_enabled = settings.solitude_reminder_enabled
FROM reminder_settings settings
WHERE settings.puppy_id = puppy_member.puppy_id;

ALTER TABLE reminder_settings
    DROP COLUMN walk_reminder_enabled,
    DROP COLUMN meal_reminder_enabled,
    DROP COLUMN solitude_reminder_enabled;
