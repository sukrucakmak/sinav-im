package im.sinav.api.exam;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import im.sinav.api.common.ApiException;
import im.sinav.api.config.AppProperties;
import im.sinav.api.curriculum.CurriculumController;
import im.sinav.api.curriculum.Question;
import im.sinav.api.curriculum.QuestionRepository;
import im.sinav.api.curriculum.Topic;
import im.sinav.api.curriculum.TopicRepository;
import im.sinav.api.exam.ExamDtos.AnswerRequest;
import im.sinav.api.exam.ExamDtos.CreateExamRequest;
import im.sinav.api.exam.ExamDtos.ExamSummary;
import im.sinav.api.exam.ExamDtos.ExamView;
import im.sinav.api.exam.ExamDtos.QuestionView;
import im.sinav.api.exam.ExamDtos.ResultView;
import im.sinav.api.exam.ExamDtos.TopicRef;
import im.sinav.api.user.UserRepository;

@Service
public class ExamService {

    static final List<Integer> ALLOWED_COUNTS = List.of(10, 20);

    private final ExamRepository exams;
    private final TopicRepository topics;
    private final QuestionRepository questions;
    private final UserRepository users;
    private final AppProperties props;
    private final Clock clock;

    public ExamService(ExamRepository exams, TopicRepository topics, QuestionRepository questions,
            UserRepository users, AppProperties props) {
        this.exams = exams;
        this.topics = topics;
        this.questions = questions;
        this.users = users;
        this.props = props;
        this.clock = Clock.systemUTC();
    }

    @Transactional
    public ExamView create(Long userId, CreateExamRequest req) {
        if (!ALLOWED_COUNTS.contains(req.questionCount())) {
            throw ApiException.badRequest("Sınav 10 ya da 20 sorudan oluşabilir.");
        }
        Topic from = topics.findById(req.fromTopicId())
                .orElseThrow(() -> ApiException.badRequest("Başlangıç konusu bulunamadı."));
        Topic to = topics.findById(req.toTopicId())
                .orElseThrow(() -> ApiException.badRequest("Bitiş konusu bulunamadı."));
        int grade = from.getTheme().getGrade();
        String subject = from.getTheme().getSubject();
        if (to.getTheme().getGrade() != grade || !to.getTheme().getSubject().equals(subject)) {
            throw ApiException.badRequest("Konular aynı sınıf ve derse ait olmalı.");
        }
        if (from.getSortOrder() > to.getSortOrder()) {
            Topic tmp = from;
            from = to;
            to = tmp;
        }
        final int lo = from.getSortOrder();
        final int hi = to.getSortOrder();
        List<Topic> range = topics.findAllInCourse(grade, subject).stream()
                .filter(t -> t.getSortOrder() >= lo && t.getSortOrder() <= hi)
                .toList();
        List<Question> picked = pickQuestions(questions.findByTopicInAndActiveTrue(range), req.questionCount());
        if (picked.size() < req.questionCount()) {
            throw ApiException.badRequest("Seçilen konu aralığında yeterli soru yok (" + picked.size()
                    + " soru var). Aralığı genişletin ya da daha az soru seçin.");
        }

        int duration = req.questionCount() * props.exam().secondsPerQuestion();
        Exam exam = new Exam(users.getReferenceById(userId), grade, subject, from, to, req.questionCount(),
                duration, Instant.now(clock));
        int pos = 1;
        for (Question q : picked) {
            exam.getQuestions().add(new ExamQuestion(exam, q, pos++));
        }
        exams.save(exam);
        return toView(exam);
    }

    /**
     * Konulara dengeli dağılım: her konunun soruları karıştırılır, konular sırayla
     * dolaşılarak (round-robin) soru alınır. Sonuç sırası da karıştırılır; aynı okuma
     * metnine bağlı sorular arka arkaya gelir.
     */
    static List<Question> pickQuestions(List<Question> pool, int count) {
        Map<Long, List<Question>> byTopic = new LinkedHashMap<>();
        for (Question q : pool) {
            byTopic.computeIfAbsent(q.getTopic().getId(), k -> new ArrayList<>()).add(q);
        }
        List<Deque<Question>> queues = new ArrayList<>();
        for (List<Question> list : byTopic.values()) {
            Collections.shuffle(list, ThreadLocalRandom.current());
            queues.add(new ArrayDeque<>(list));
        }
        Collections.shuffle(queues, ThreadLocalRandom.current());
        List<Question> result = new ArrayList<>(count);
        while (result.size() < count && queues.stream().anyMatch(d -> !d.isEmpty())) {
            for (Deque<Question> d : queues) {
                if (result.size() >= count) {
                    break;
                }
                if (!d.isEmpty()) {
                    result.add(d.poll());
                }
            }
        }
        Collections.shuffle(result, ThreadLocalRandom.current());
        return groupByPassage(result);
    }

    /** Aynı okuma metnini paylaşan soruları ilkinin yerinde, sırası korunarak bir araya toplar. */
    static List<Question> groupByPassage(List<Question> questions) {
        Map<Object, List<Question>> groups = new LinkedHashMap<>();
        for (Question q : questions) {
            Object key = q.getPassage() != null ? q.getPassage() : q;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(q);
        }
        return groups.values().stream().flatMap(List::stream).toList();
    }

    @Transactional
    public ExamView get(Long userId, Long examId) {
        Exam exam = load(userId, examId);
        finishIfExpired(exam);
        return toView(exam);
    }

    @Transactional
    public ExamView answer(Long userId, Long examId, AnswerRequest req) {
        Exam exam = load(userId, examId);
        if (!finishIfExpired(exam) && !exam.isFinished()) {
            ExamQuestion eq = byPosition(exam, req.position());
            if (req.selectedIndex() != null && req.selectedIndex() >= eq.getQuestion().getOptions().length) {
                throw ApiException.badRequest("Geçersiz seçenek.");
            }
            eq.setSelectedIndex(req.selectedIndex());
            addTime(exam, eq, req.timeSpentDeltaMs());
        }
        return toView(exam);
    }

    @Transactional
    public ExamView recordTime(Long userId, Long examId, int position, long deltaMs) {
        Exam exam = load(userId, examId);
        if (!finishIfExpired(exam) && !exam.isFinished()) {
            addTime(exam, byPosition(exam, position), deltaMs);
        }
        return toView(exam);
    }

    @Transactional
    public ExamView finish(Long userId, Long examId) {
        Exam exam = load(userId, examId);
        if (!exam.isFinished()) {
            exam.finish(Instant.now(clock));
        }
        return toView(exam);
    }

    @Transactional
    public List<ExamSummary> list(Long userId) {
        return exams.findAllForUser(userId).stream()
                .peek(this::finishIfExpired)
                .map(e -> new ExamSummary(e.getId(), status(e), e.getGrade(), e.getSubject(),
                        CurriculumController.subjectTitle(e.getSubject()),
                        ref(e.getFromTopic()), ref(e.getToTopic()), e.getQuestionCount(), e.getStartedAt(),
                        e.getFinishedAt(), result(e)))
                .toList();
    }

    /** Yönetici görünümü: sınavın sahibinden bağımsız, doğru cevaplar her zaman görünür. */
    @Transactional
    public ExamView adminGet(Long examId) {
        Exam exam = exams.findById(examId).orElseThrow(() -> ApiException.notFound("Sınav bulunamadı."));
        finishIfExpired(exam);
        return toView(exam, true);
    }

    @Transactional(readOnly = true)
    public Long ownerOf(Long examId) {
        return exams.findById(examId).map(e -> e.getUser().getId())
                .orElseThrow(() -> ApiException.notFound("Sınav bulunamadı."));
    }

    private void addTime(Exam exam, ExamQuestion eq, Long deltaMs) {
        if (deltaMs == null || deltaMs <= 0) {
            return;
        }
        // Tek seferde sınav süresinden fazla süre eklenmesin (istemci saati hatalarına karşı).
        eq.addTimeSpent(Math.min(deltaMs, exam.getDurationSeconds() * 1000L));
    }

    private Exam load(Long userId, Long examId) {
        return exams.findForUser(examId, userId)
                .orElseThrow(() -> ApiException.notFound("Sınav bulunamadı."));
    }

    private ExamQuestion byPosition(Exam exam, Integer position) {
        return exam.getQuestions().stream()
                .filter(q -> q.getPosition() == position)
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("Geçersiz soru numarası."));
    }

    /** Süresi dolmuş sınavı otomatik bitirir; bitirdiyse true döner. */
    private boolean finishIfExpired(Exam exam) {
        if (!exam.isFinished() && Instant.now(clock).isAfter(exam.getEndsAt())) {
            exam.finish(exam.getEndsAt());
            return true;
        }
        return false;
    }

    private ExamView toView(Exam exam) {
        return toView(exam, false);
    }

    private ExamView toView(Exam exam, boolean revealAnswers) {
        boolean finished = exam.isFinished() || revealAnswers;
        List<QuestionView> qs = exam.getQuestions().stream()
                .map(eq -> {
                    Question q = eq.getQuestion();
                    return new QuestionView(eq.getPosition(), q.getTopic().getCode(), q.getTopic().getTitle(),
                            q.getPassage(), q.getText(), q.getSvg(), List.of(q.getOptions()), eq.getSelectedIndex(),
                            eq.getTimeSpentMs(), finished ? q.getAnswer() : null,
                            finished ? q.getExplanation() : null);
                })
                .toList();
        return new ExamView(exam.getId(), status(exam), exam.getGrade(), exam.getSubject(),
                CurriculumController.subjectTitle(exam.getSubject()),
                ref(exam.getFromTopic()), ref(exam.getToTopic()), exam.getQuestionCount(),
                exam.getDurationSeconds(), exam.getStartedAt(), exam.getEndsAt(), exam.getFinishedAt(),
                Instant.now(clock), qs, result(exam));
    }

    private static String status(Exam e) {
        return e.isFinished() ? "FINISHED" : "IN_PROGRESS";
    }

    private static TopicRef ref(Topic t) {
        return new TopicRef(t.getId(), t.getCode(), t.getTitle());
    }

    private static ResultView result(Exam e) {
        if (!e.isFinished()) {
            return null;
        }
        int score = Math.round(e.getCorrectCount() * 100f / e.getQuestionCount());
        return new ResultView(e.getCorrectCount(), e.getWrongCount(), e.getEmptyCount(), score);
    }
}
