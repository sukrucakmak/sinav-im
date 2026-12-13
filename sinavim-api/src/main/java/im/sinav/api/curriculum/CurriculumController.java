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

    public record CourseView(int grade, String subject, String subjectTitle, List<ThemeView> themes) {
    }

    private final ThemeRepository themes;
    private final QuestionRepository questions;

    public CurriculumController(ThemeRepository themes, QuestionRepository questions) {
        this.themes = themes;
        this.questions = questions;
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

    static String subjectTitle(String subject) {
        return switch (subject) {
            case "MATEMATIK" -> "Matematik";
            case "TURKCE" -> "Türkçe";
            case "HAYAT_BILGISI" -> "Hayat Bilgisi";
            case "FEN_BILIMLERI" -> "Fen Bilimleri";
            default -> subject;
        };
    }
}
