ALTER TABLE checklist_item
    ADD COLUMN category VARCHAR(12) NOT NULL DEFAULT 'PREPARATION'
        CHECK (category IN ('EQUIPMENT', 'PREPARATION'));

-- Same items as ChecklistDefaults, for the puppies created before it. A label already there is left as it is.
INSERT INTO checklist_item (puppy_id, label, category)
SELECT puppy.id, defaults.label, defaults.category
FROM puppy
CROSS JOIN (VALUES
    (1, 'Panier + coussin', 'EQUIPMENT'),
    (2, 'Gamelles (1 pour l''eau, 1 pour la nourriture)', 'EQUIPMENT'),
    (3, 'Jouets', 'EQUIPMENT'),
    (4, 'Laisse courte', 'EQUIPMENT'),
    (5, 'Longe', 'EQUIPMENT'),
    (6, 'Collier', 'EQUIPMENT'),
    (7, 'Harnais', 'EQUIPMENT'),
    (8, 'Cage de transport (optionnel)', 'EQUIPMENT'),
    (9, 'Croquettes', 'EQUIPMENT'),
    (10, 'Sécuriser les fils qui pendent', 'PREPARATION')
) AS defaults (position, label, category)
WHERE NOT EXISTS (
    SELECT 1 FROM checklist_item item
    WHERE item.puppy_id = puppy.id AND LOWER(item.label) = LOWER(defaults.label))
ORDER BY puppy.id, defaults.position;
