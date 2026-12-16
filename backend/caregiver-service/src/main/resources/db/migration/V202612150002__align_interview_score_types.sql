ALTER TABLE caregiver_interviews
    ALTER COLUMN communication_score TYPE integer USING communication_score::integer,
    ALTER COLUMN ethics_score TYPE integer USING ethics_score::integer,
    ALTER COLUMN scenario_score TYPE integer USING scenario_score::integer,
    ALTER COLUMN professional_skill_score TYPE integer USING professional_skill_score::integer;
