package im.sinav.api.exam;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class ExamDtos {

    private ExamDtos() {
    }

    /**
     * Tek ders sınavı: fromTopicId ve toTopicId. Karışık sınav: grade ve en az iki ders içeren parts;
     * her parçada konu aralığı verilmezse dersin tüm konuları alınır.
     */
    public record CreateExamRequest(
            Integer grade,
            String subject,
            Long fromTopicId,
            Long toTopicId,
            @NotNull(message = "Soru sayısını seçin.") Integer questionCount,
            List<PartRequest> parts) {
    }

    public record PartRequest(String subject, Long fromTopicId, Long toTopicId) {
    }

    /** Karışık sınav önizlemesi: dersin alacağı soru sayısı; min ve max farklıysa ders dönüşümlüdür. */
    public record DistributionView(String subject, String subjectTitle, int weight, int min, int max) {
    }

    public record PartView(
            String subject,
            String subjectTitle,
            TopicRef fromTopic,
            TopicRef toTopic,
            int questionCount,
            ResultView result) {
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
            String subject,
            String subjectTitle,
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
            boolean mixed,
            TopicRef fromTopic,
            TopicRef toTopic,
            List<PartView> parts,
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
            boolean mixed,
            TopicRef fromTopic,
            TopicRef toTopic,
            List<PartView> parts,
            int questionCount,
            Instant startedAt,
            Instant finishedAt,
            ResultView result) {
    }
}
