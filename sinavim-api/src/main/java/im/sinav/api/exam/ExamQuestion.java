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

import im.sinav.api.curriculum.Question;

@Entity
@Table(name = "exam_question")
public class ExamQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private int position;

    @Column(name = "selected_index")
    private Integer selectedIndex;

    @Column(name = "time_spent_ms", nullable = false)
    private long timeSpentMs;

    protected ExamQuestion() {
    }

    public ExamQuestion(Exam exam, Question question, int position) {
        this.exam = exam;
        this.question = question;
        this.position = position;
    }

    public boolean isCorrect() {
        return selectedIndex != null && selectedIndex == question.getAnswer();
    }

    public Long getId() {
        return id;
    }

    public Exam getExam() {
        return exam;
    }

    public Question getQuestion() {
        return question;
    }

    public int getPosition() {
        return position;
    }

    public Integer getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(Integer selectedIndex) {
        this.selectedIndex = selectedIndex;
    }

    public long getTimeSpentMs() {
        return timeSpentMs;
    }

    public void addTimeSpent(long ms) {
        this.timeSpentMs += ms;
    }
}
