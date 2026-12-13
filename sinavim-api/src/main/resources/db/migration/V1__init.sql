CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255),
    google_sub    VARCHAR(255),
    display_name  VARCHAR(100),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_app_user_username ON app_user (lower(username));
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));
CREATE UNIQUE INDEX ux_app_user_google_sub ON app_user (google_sub);

CREATE TABLE theme (
    id         BIGSERIAL PRIMARY KEY,
    grade      INT          NOT NULL,
    subject    VARCHAR(40)  NOT NULL,
    sort_order INT          NOT NULL,
    title      VARCHAR(200) NOT NULL,
    CONSTRAINT ux_theme UNIQUE (grade, subject, sort_order)
);

CREATE TABLE topic (
    id         BIGSERIAL PRIMARY KEY,
    theme_id   BIGINT       NOT NULL REFERENCES theme (id),
    code       VARCHAR(40)  NOT NULL UNIQUE,
    sort_order INT          NOT NULL,
    title      VARCHAR(300) NOT NULL
);
CREATE INDEX ix_topic_theme ON topic (theme_id);

CREATE TABLE question (
    id          BIGSERIAL PRIMARY KEY,
    topic_id    BIGINT       NOT NULL REFERENCES topic (id),
    external_id VARCHAR(60)  NOT NULL UNIQUE,
    text        TEXT         NOT NULL,
    svg         TEXT,
    options     TEXT[]       NOT NULL,
    answer      INT          NOT NULL,
    explanation TEXT,
    difficulty  INT          NOT NULL DEFAULT 1,
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE INDEX ix_question_topic ON question (topic_id) WHERE active;

CREATE TABLE exam (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT      NOT NULL REFERENCES app_user (id),
    grade            INT         NOT NULL,
    subject          VARCHAR(40) NOT NULL,
    from_topic_id    BIGINT      NOT NULL REFERENCES topic (id),
    to_topic_id      BIGINT      NOT NULL REFERENCES topic (id),
    question_count   INT         NOT NULL,
    duration_seconds INT         NOT NULL,
    started_at       TIMESTAMPTZ NOT NULL,
    ends_at          TIMESTAMPTZ NOT NULL,
    finished_at      TIMESTAMPTZ,
    correct_count    INT,
    wrong_count      INT,
    empty_count      INT
);
CREATE INDEX ix_exam_user ON exam (user_id, started_at DESC);

CREATE TABLE exam_question (
    id             BIGSERIAL PRIMARY KEY,
    exam_id        BIGINT   NOT NULL REFERENCES exam (id) ON DELETE CASCADE,
    question_id    BIGINT   NOT NULL REFERENCES question (id),
    position       INT      NOT NULL,
    selected_index INT     ,
    time_spent_ms  BIGINT   NOT NULL DEFAULT 0,
    CONSTRAINT ux_exam_question UNIQUE (exam_id, position)
);
