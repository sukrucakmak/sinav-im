package im.sinav.api.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import im.sinav.api.exam.ExamDtos.ExamSummary;
import im.sinav.api.exam.ExamDtos.ExamView;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record Totals(
            long users,
            long usersLast7d,
            long usersLast30d,
            long googleUsers,
            long activeUsersLast7d,
            long exams,
            long finishedExams,
            long examsLast7d,
            Integer avgScore,
            long answeredQuestions,
            long avgMsPerQuestion) {
    }

    public record DailyPoint(LocalDate date, long signups, long exams) {
    }

    public record ScoreBucket(String label, int from, int to, long count) {
    }

    public record TopicStat(String code, String title, int grade, String subject, String subjectTitle, int theme, long asked, long correct, long empty, long avgMs) {
    }

    public record UserRow(
            Long id,
            String username,
            String email,
            String displayName,
            String role,
            boolean hasPassword,
            boolean hasGoogle,
            Instant createdAt,
            Instant lastLoginAt,
            long examCount,
            long finishedCount,
            Integer avgScore,
            Integer bestScore,
            Instant lastExamAt,
            long totalTimeMs) {
    }

    public record Overview(
            Totals totals,
            List<DailyPoint> daily,
            List<ScoreBucket> scores,
            List<TopicStat> topics,
            List<UserRow> recentUsers,
            List<UserRow> topUsers) {
    }

    public record Page<T>(List<T> items, long total, int page, int size) {
    }

    public record UserDetail(UserRow user, List<ExamSummary> exams, List<TopicStat> topics) {
    }

    public record ExamRow(
            Long id,
            Long userId,
            String username,
            int grade,
            String subject,
            String subjectTitle,
            boolean mixed,
            List<String> partSubjectTitles,
            String fromTopicCode,
            String fromTopicTitle,
            String toTopicCode,
            String toTopicTitle,
            int questionCount,
            Instant startedAt,
            Instant finishedAt,
            Integer correct,
            Integer wrong,
            Integer empty,
            Integer score,
            long totalTimeMs) {
    }

    public record UserRef(Long id, String username, String displayName) {
    }

    public record ExamDetail(UserRef user, ExamView exam) {
    }
}
