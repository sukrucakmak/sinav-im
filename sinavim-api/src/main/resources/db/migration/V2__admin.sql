ALTER TABLE app_user
    ADD COLUMN role          VARCHAR(20) NOT NULL DEFAULT 'USER',
    ADD COLUMN last_login_at TIMESTAMPTZ;

UPDATE app_user SET last_login_at = created_at;

CREATE INDEX ix_app_user_created ON app_user (created_at DESC);
CREATE INDEX ix_exam_started ON exam (started_at DESC);
CREATE INDEX ix_exam_question_exam ON exam_question (exam_id);
