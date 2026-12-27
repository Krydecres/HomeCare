ALTER TABLE verification_documents ADD COLUMN back_file_key_enc text;
ALTER TABLE verification_documents ADD COLUMN issuing_authority varchar(160);
ALTER TABLE verification_documents ADD COLUMN scope_service_codes text;
ALTER TABLE verification_documents ADD COLUMN degree_school varchar(160);
ALTER TABLE verification_documents ADD COLUMN degree_major varchar(160);
ALTER TABLE verification_documents ADD COLUMN graduation_year integer;
