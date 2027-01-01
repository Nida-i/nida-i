-- Édition du recueil suivie par l'élève : la référence (poème, vers) n'a de sens que dans cette édition.
-- Jusqu'ici, la base ne pouvait contenir que le recueil fictif, dont l'édition s'appelle « sample ».
ALTER TABLE student ADD COLUMN edition varchar(30) NOT NULL DEFAULT 'sample';
ALTER TABLE student ALTER COLUMN edition DROP DEFAULT;
