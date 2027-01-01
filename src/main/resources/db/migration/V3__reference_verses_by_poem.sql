-- Le recueil vient désormais de library--referentiel, gardé en mémoire : plus aucune table de recueil.
-- La progression est une référence (poème, vers) au lieu d'un identifiant technique.

ALTER TABLE student
    ADD COLUMN last_validated_poem  integer,
    ADD COLUMN last_validated_verse integer;

-- Jusqu'ici, la base ne pouvait contenir que le recueil fictif : 60 chapitres de 10 vers, appris du dernier au premier.
-- L'élève garde la même position dans le parcours, traduite dans le recueil fictif de la library,
-- dont les poèmes se répètent par groupes de trois (4, 11 et 15 vers, soit 30 vers par groupe).
WITH placed AS (
    SELECT s.id AS student_id,
           -- rang du vers dans l'ordre du recueil, à partir de 0
           (59 - (v.learning_index - 1) / 10) * 10 + (v.learning_index - 1) % 10 AS position
    FROM student s
    JOIN verse v ON v.id = s.last_validated_verse_id
), grouped AS (
    SELECT student_id, position / 30 AS poem_group, position % 30 AS rank_in_group
    FROM placed
)
UPDATE student
SET last_validated_poem  = poem_group * 3 + CASE WHEN rank_in_group < 4 THEN 1 WHEN rank_in_group < 15 THEN 2 ELSE 3 END,
    last_validated_verse = rank_in_group + 1 - CASE WHEN rank_in_group < 4 THEN 0 WHEN rank_in_group < 15 THEN 4 ELSE 15 END
FROM grouped
WHERE student.id = grouped.student_id;

ALTER TABLE student
    DROP COLUMN last_validated_verse_id,
    ADD CONSTRAINT student_last_validated_check CHECK (
        (last_validated_poem IS NULL AND last_validated_verse IS NULL)
        OR (last_validated_poem IS NOT NULL AND last_validated_verse IS NOT NULL
            AND last_validated_poem > 0 AND last_validated_verse > 0));

DROP TABLE verse;
DROP TABLE poem;
DROP TABLE chapter;
