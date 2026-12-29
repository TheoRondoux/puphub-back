-- Only the default commands "Reste" and "Rappel" had no achievement; every command now has one.
UPDATE command SET has_achievement = TRUE WHERE NOT has_achievement;
