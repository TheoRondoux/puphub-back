ALTER TABLE checklist_item
    ADD COLUMN category VARCHAR(12) NOT NULL DEFAULT 'PREPARATION'
        CHECK (category IN ('EQUIPMENT', 'PREPARATION'));

-- Same items as ChecklistDefaults, for the puppies created before it. A label already there is left as it is.
INSERT INTO checklist_item (puppy_id, label, category)
SELECT puppy.id, defaults.label, defaults.category
FROM puppy
CROSS JOIN (VALUES
    (1, 'Panier en plastique à rebords + coussin confortable (ou support peu destructible) + plaid', 'EQUIPMENT'),
    (2, 'Gamelles (1 pour l''eau, 1 pour la nourriture - privilégier l''inox)', 'EQUIPMENT'),
    (3, 'Jouets d''interaction (à ne pas laisser traîner)', 'EQUIPMENT'),
    (4, 'Jouets d''occupation', 'EQUIPMENT'),
    (5, 'Laisse courte', 'EQUIPMENT'),
    (6, 'Longe', 'EQUIPMENT'),
    (7, 'Collier', 'EQUIPMENT'),
    (8, 'Harnais', 'EQUIPMENT'),
    (9, 'Cage de transport (optionnel)', 'EQUIPMENT'),
    (10, 'Boîte de conservation et croquettes (en priorité celles de l''élevage)', 'EQUIPMENT'),
    (11, 'Sécuriser et ranger tout ce qui est en dessous d''1 mètre', 'PREPARATION'),
    (12, 'Sécuriser les fils qui pendouillent', 'PREPARATION'),
    (13, 'Ranger les coussins du canapé et ne laisser que le sien dans un premier temps (s''il y a droit)', 'PREPARATION'),
    (14, 'Faire du repérage pour les futurs lieux de balade', 'PREPARATION'),
    (15, 'Visiter les vétérinaires aux alentours', 'PREPARATION')
) AS defaults (position, label, category)
WHERE NOT EXISTS (
    SELECT 1 FROM checklist_item item
    WHERE item.puppy_id = puppy.id AND LOWER(item.label) = LOWER(defaults.label))
ORDER BY puppy.id, defaults.position;
