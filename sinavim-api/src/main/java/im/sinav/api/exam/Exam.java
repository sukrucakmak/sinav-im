package im.sinav.api.exam;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import im.sinav.api.curriculum.Topic;
import im.sinav.api.user.User;

@Entity
@Table(name = "exam")
public class Exam {

    /** Karışık sınavın ders kodu; konu aralıkları parçalarda tutulur. */
    public static final String MIXED = "KARMA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private int grade;

    @Column(nullable = false, length = 40)
    private String subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_topic_id")
    private Topic fromTopic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_topic_id")
    private Topic toTopic;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "correct_count")
    private Integer correctCount;

    @Column(name = "wrong_count")
    private Integer wrongCount;

    @Column(name = "empty_count")
    private Integer emptyCount;

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ExamQuestion> questions = new ArrayList<>();

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("partOrder")
    private List<ExamPart> parts = new ArrayList<>();

    protected Exam() {
    }

    public Exam(User user, int grade, String subject, Topic fromTopic, Topic toTopic, int questionCount,
            int durationSeconds, Instant startedAt) {
        this.user = user;
        this.grade = grade;
        this.subject = subject;
        this.fromTopic = fromTopic;
        this.toTopic = toTopic;
        this.questionCount = questionCount;
        this.durationSeconds = durationSeconds;
        this.startedAt = startedAt;
        this.endsAt = startedAt.plusSeconds(durationSeconds);
    }

    public boolean isMixed() {
        return MIXED.equals(subject);
    }

    public boolean isFinished() {
        return finishedAt != null;
    }

    public void finish(Instant at) {
        int correct = 0;
        int empty = 0;
        for (ExamQuestion q : questions) {
            if (q.getSelectedIndex() == null) {
                empty++;
            } else if (q.isCorrect()) {
                correct++;
            }
        }
        this.correctCount = correct;
        this.emptyCount = empty;
        this.wrongCount = questions.size() - correct - empty;
        this.finishedAt = at.isAfter(endsAt) ? endsAt : at;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public int getGrade() {
        return grade;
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

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public Integer getWrongCount() {
        return wrongCount;
    }

    public Integer getEmptyCount() {
        return emptyCount;
    }

    public List<ExamQuestion> getQuestions() {
        return questions;
    }

    public List<ExamPart> getParts() {
        return parts;
    }
}
