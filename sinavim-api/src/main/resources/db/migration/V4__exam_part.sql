-- Karışık sınav: bir sınav birden çok dersten (parçadan) oluşabilir.
CREATE TABLE exam_part (
    id             BIGSERIAL PRIMARY KEY,
    exam_id        BIGINT      NOT NULL REFERENCES exam (id) ON DELETE CASCADE,
    part_order     INT         NOT NULL,
    subject        VARCHAR(40) NOT NULL,
    from_topic_id  BIGINT      NOT NULL REFERENCES topic (id),
    to_topic_id    BIGINT      NOT NULL REFERENCES topic (id),
    question_count INT         NOT NULL,
    CONSTRAINT ux_exam_part UNIQUE (exam_id, part_order)
);

-- Geçmiş sınavlar tek parçalı sınav olarak taşınır.
INSERT INTO exam_part (exam_id, part_order, subject, from_topic_id, to_topic_id, question_count)
SELECT id, 1, subject, from_topic_id, to_topic_id, question_count FROM exam;

-- Karışık sınavda ders 'KARMA' olur, konu aralığı parçalarda tutulur.
ALTER TABLE exam ALTER COLUMN from_topic_id DROP NOT NULL;
ALTER TABLE exam ALTER COLUMN to_topic_id DROP NOT NULL;
