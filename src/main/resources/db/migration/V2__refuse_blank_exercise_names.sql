ALTER TABLE exercises
ADD CONSTRAINT exercises_name_not_blank
CHECK (btrim(name) <> '');
