package im.sinav.api.exam;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import im.sinav.api.curriculum.Topic;

/** Sınavın bir dersten gelen bölümü: ders, konu aralığı ve o dersten sorulan soru sayısı. */
@Entity
@Table(name = "exam_part")
public class ExamPart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "part_order", nullable = false)
    private int partOrder;

    @Column(nullable = false, length = 40)
    private String subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_topic_id")
    private Topic fromTopic;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_topic_id")
    private Topic toTopic;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    protected ExamPart() {
    }

    public ExamPart(Exam exam, int partOrder, String subject, Topic fromTopic, Topic toTopic, int questionCount) {
        this.exam = exam;
        this.partOrder = partOrder;
        this.subject = subject;
        this.fromTopic = fromTopic;
        this.toTopic = toTopic;
        this.questionCount = questionCount;
    }

    public int getPartOrder() {
        return partOrder;
    }

    public String getSubject() {
        return subject;
    }

    public Topic getFromTopic() {
        return fromTopic;
    }

    public Topic getToTopic() {
        return toTopic;
    }

    public int getQuestionCount() {
        return questionCount;
    }
}
