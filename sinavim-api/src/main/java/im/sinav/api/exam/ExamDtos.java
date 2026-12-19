package im.sinav.api.exam;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class ExamDtos {

    private ExamDtos() {
    }

    public record CreateExamRequest(
            Integer grade,
            String subject,
            @NotNull(message = "Başlangıç konusunu seçin.") Long fromTopicId,
            @NotNull(message = "Bitiş konusunu seçin.") Long toTopicId,
            @NotNull(message = "Soru sayısını seçin.") Integer questionCount) {
    }

    public record AnswerRequest(
            @NotNull @Min(1) Integer position,
            @Min(0) @Max(5) Integer selectedIndex,
            @Min(0) Long timeSpentDeltaMs) {
    }

    public record TimeRequest(@NotNull @Min(1) Integer position, @NotNull @Min(0) Long timeSpentDeltaMs) {
    }

    public record TopicRef(Long id, String code, String title) {
    }

    public record QuestionView(
            int position,
            String topicCode,
            String topicTitle,
            String passage,
            String text,
            String svg,
            List<String> options,
            Integer selectedIndex,
            long timeSpentMs,
            Integer correctIndex,
            String explanation) {
    }

    public record ResultView(int correct, int wrong, int empty, int score) {
    }

    public record ExamView(
            Long id,
            String status,
            int grade,
            String subject,
            String subjectTitle,
            TopicRef fromTopic,
            TopicRef toTopic,
            int questionCount,
            int durationSeconds,
            Instant startedAt,
            Instant endsAt,
            Instant finishedAt,
            Instant serverTime,
            List<QuestionView> questions,
            ResultView result) {
    }

    public record ExamSummary(
            Long id,
            String status,
            int grade,
            String subject,
            String subjectTitle,
            TopicRef fromTopic,
            TopicRef toTopic,
            int questionCount,
            Instant startedAt,
            Instant finishedAt,
            ResultView result) {
    }
}
