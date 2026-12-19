package im.sinav.api.curriculum;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/curriculum")
public class CurriculumController {

    public record TopicView(Long id, String code, String title, int sortOrder, long questionCount) {
    }

    public record ThemeView(int order, String title, List<TopicView> topics) {
    }

    /** Ders kartı: içeriği olmayan (soru sayısı 0) ders arayüzde "Yakında" görünür. */
    public record CourseSummary(int grade, String subject, String subjectTitle, long topicCount, long questionCount,
            boolean available) {
    }

    /** Sınıflara göre öğretilen dersler, gösterim sırasıyla. İçeriği eklenen ders kendiliğinden açılır. */
    static final Map<Integer, List<String>> CATALOG = Map.of(
            3, List.of("TURKCE", "MATEMATIK", "FEN_BILIMLERI", "HAYAT_BILGISI", "INGILIZCE"),
            4, List.of("TURKCE", "MATEMATIK", "FEN_BILIMLERI", "SOSYAL_BILGILER", "INGILIZCE"));

    /** Dersin sınıftaki gösterim sırası; karışık sınavda sorular bu sırayla gruplanır. */
    public static int subjectOrder(int grade, String subject) {
        int i = CATALOG.getOrDefault(grade, List.of()).indexOf(subject);
        return i < 0 ? Integer.MAX_VALUE : i;
    }

    public record CourseView(int grade, String subject, String subjectTitle, List<ThemeView> themes) {
    }

    private final ThemeRepository themes;
    private final QuestionRepository questions;

    public CurriculumController(ThemeRepository themes, QuestionRepository questions) {
        this.themes = themes;
        this.questions = questions;
    }

    @GetMapping("/courses")
    @Transactional(readOnly = true)
    public List<CourseSummary> courses() {
        Map<String, QuestionRepository.CourseCount> counts = questions.countActiveByCourse().stream()
                .collect(Collectors.toMap(c -> c.getGrade() + "/" + c.getSubject(), c -> c));
        java.util.SortedSet<Integer> grades = new java.util.TreeSet<>(CATALOG.keySet());
        counts.values().forEach(c -> grades.add(c.getGrade()));
        List<CourseSummary> result = new java.util.ArrayList<>();
        for (int grade : grades) {
            List<String> subjects = new java.util.ArrayList<>(CATALOG.getOrDefault(grade, List.of()));
            // Katalogda olmayan ama içeriği yüklenmiş dersler de listelenir
            counts.values().stream()
                    .filter(c -> c.getGrade() == grade && !subjects.contains(c.getSubject()))
                    .map(QuestionRepository.CourseCount::getSubject).sorted().forEach(subjects::add);
            for (String subject : subjects) {
                QuestionRepository.CourseCount c = counts.get(grade + "/" + subject);
                long topicCount = c == null ? 0 : c.getTopics();
                long questionCount = c == null ? 0 : c.getCount();
                result.add(new CourseSummary(grade, subject, subjectTitle(subject), topicCount, questionCount,
                        questionCount > 0));
            }
        }
        return result;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public CourseView course(@RequestParam(defaultValue = "3") int grade,
            @RequestParam(defaultValue = "MATEMATIK") String subject) {
        Map<Long, Long> counts = questions.countActiveByTopic().stream()
                .collect(Collectors.toMap(QuestionRepository.TopicCount::getTopicId,
                        QuestionRepository.TopicCount::getCount));
        List<ThemeView> themeViews = themes.findByGradeAndSubjectOrderBySortOrder(grade, subject).stream()
                .map(th -> new ThemeView(th.getSortOrder(), th.getTitle(), th.getTopics().stream()
                        .map(t -> new TopicView(t.getId(), t.getCode(), t.getTitle(), t.getSortOrder(),
                                counts.getOrDefault(t.getId(), 0L)))
                        .toList()))
                .toList();
        return new CourseView(grade, subject, subjectTitle(subject), themeViews);
    }

    public static String subjectTitle(String subject) {
        return switch (subject) {
            case "MATEMATIK" -> "Matematik";
            case "TURKCE" -> "Türkçe";
            case "HAYAT_BILGISI" -> "Hayat Bilgisi";
            case "FEN_BILIMLERI" -> "Fen Bilimleri";
            case "SOSYAL_BILGILER" -> "Sosyal Bilgiler";
            case "INGILIZCE" -> "İngilizce";
            case "KARMA" -> "Karışık";
            default -> subject;
        };
    }
}
