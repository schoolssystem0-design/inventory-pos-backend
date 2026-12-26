-- Simple Mode: a user who sees the short home screen and the big-button till.
ALTER TABLE app_user ADD COLUMN simple_mode BOOLEAN NOT NULL DEFAULT FALSE;
