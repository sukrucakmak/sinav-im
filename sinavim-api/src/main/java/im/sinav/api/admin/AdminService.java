package im.sinav.api.admin;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import im.sinav.api.admin.AdminDtos.DailyPoint;
import im.sinav.api.admin.AdminDtos.ExamDetail;
import im.sinav.api.admin.AdminDtos.ExamRow;
import im.sinav.api.admin.AdminDtos.Overview;
import im.sinav.api.admin.AdminDtos.Page;
import im.sinav.api.admin.AdminDtos.ScoreBucket;
import im.sinav.api.admin.AdminDtos.TopicStat;
import im.sinav.api.admin.AdminDtos.Totals;
import im.sinav.api.admin.AdminDtos.UserDetail;
import im.sinav.api.admin.AdminDtos.UserRef;
import im.sinav.api.admin.AdminDtos.UserRow;
import im.sinav.api.common.ApiException;
import im.sinav.api.curriculum.CurriculumController;
import im.sinav.api.exam.ExamExpiryJob;
import im.sinav.api.exam.ExamService;
import im.sinav.api.user.UserRepository;

/** Yönetim paneli için salt okunur raporlar. Toplamalar doğrudan SQL ile yapılır. */
@Service
public class AdminService {

    /** Günlük gruplamalar Türkiye saatine göre yapılır. */
    private static final String TZ = "Europe/Istanbul";

    private static final Map<String, String> USER_SORTS = Map.of(
            "createdAt", "u.created_at",
            "lastLoginAt", "u.last_login_at",
            "username", "lower(u.username)",
            "examCount", "exam_count",
            "avgScore", "s.avg_score",
            "lastExamAt", "s.last_exam_at");

    private static final String USER_SELECT = """
            SELECT u.id, u.username, u.email, u.display_name, u.role, u.created_at, u.last_login_at,
                   u.password_hash IS NOT NULL AS has_password,
                   u.google_sub IS NOT NULL    AS has_google,
                   coalesce(s.exam_count, 0)     AS exam_count,
                   coalesce(s.finished_count, 0) AS finished_count,
                   s.avg_score, s.best_score, s.last_exam_at,
                   coalesce(s.total_ms, 0)       AS total_ms
              FROM app_user u
              LEFT JOIN (
                    SELECT e.user_id,
                           count(*)            AS exam_count,
                           count(e.finished_at) AS finished_count,
                           round(avg(e.correct_count * 100.0 / e.question_count)
                                 FILTER (WHERE e.finished_at IS NOT NULL))::int AS avg_score,
                           round(max(e.correct_count * 100.0 / e.question_count)
                                 FILTER (WHERE e.finished_at IS NOT NULL))::int AS best_score,
                           max(e.started_at)   AS last_exam_at,
                           sum(t.ms)           AS total_ms
                      FROM exam e
                      LEFT JOIN (SELECT exam_id, sum(time_spent_ms) AS ms FROM exam_question GROUP BY exam_id) t
                             ON t.exam_id = e.id
                     GROUP BY e.user_id) s ON s.user_id = u.id
            """;

    private static final String USER_SEARCH = """
             WHERE (lower(u.username) LIKE :q ESCAPE '\\' OR lower(u.email) LIKE :q ESCAPE '\\'
                    OR lower(coalesce(u.display_name, '')) LIKE :q ESCAPE '\\')
            """;

    private static final String TOPIC_STATS = """
            SELECT t.code, t.title, th.grade, th.subject, th.sort_order AS theme,
                   count(*)                                              AS asked,
                   count(*) FILTER (WHERE eq.selected_index = q.answer) AS correct,
                   count(*) FILTER (WHERE eq.selected_index IS NULL)    AS empty,
                   coalesce(round(avg(eq.time_spent_ms)), 0)::bigint     AS avg_ms
              FROM exam_question eq
              JOIN exam e      ON e.id = eq.exam_id AND e.finished_at IS NOT NULL
              JOIN question q  ON q.id = eq.question_id
              JOIN topic t     ON t.id = q.topic_id
              JOIN theme th    ON th.id = t.theme_id
             WHERE (:userId = 0 OR e.user_id = :userId)
             GROUP BY t.id, t.code, t.title, th.grade, th.subject, th.sort_order, t.sort_order
             ORDER BY th.grade, th.subject, th.sort_order, t.sort_order
            """;

    private final JdbcClient jdbc;
    private final ExamExpiryJob expiry;
    private final ExamService examService;
    private final UserRepository users;

    public AdminService(JdbcClient jdbc, ExamExpiryJob expiry, ExamService examService, UserRepository users) {
        this.jdbc = jdbc;
        this.expiry = expiry;
        this.examService = examService;
        this.users = users;
    }

    @Transactional
    public Overview overview() {
        expiry.finishExpired();
        Totals totals = jdbc.sql("""
                SELECT
                  (SELECT count(*) FROM app_user) AS users,
                  (SELECT count(*) FROM app_user WHERE created_at >= now() - interval '7 days')  AS users7,
                  (SELECT count(*) FROM app_user WHERE created_at >= now() - interval '30 days') AS users30,
                  (SELECT count(*) FROM app_user WHERE google_sub IS NOT NULL) AS google_users,
                  (SELECT count(DISTINCT user_id) FROM exam WHERE started_at >= now() - interval '7 days') AS active7,
                  (SELECT count(*) FROM exam) AS exams,
                  (SELECT count(*) FROM exam WHERE finished_at IS NOT NULL) AS finished,
                  (SELECT count(*) FROM exam WHERE started_at >= now() - interval '7 days') AS exams7,
                  (SELECT round(avg(correct_count * 100.0 / question_count))::int
                     FROM exam WHERE finished_at IS NOT NULL) AS avg_score,
                  (SELECT count(*) FROM exam_question eq JOIN exam e ON e.id = eq.exam_id
                    WHERE e.finished_at IS NOT NULL AND eq.selected_index IS NOT NULL) AS answered,
                  (SELECT coalesce(round(avg(eq.time_spent_ms)), 0)::bigint FROM exam_question eq
                     JOIN exam e ON e.id = eq.exam_id
                    WHERE e.finished_at IS NOT NULL AND eq.time_spent_ms > 0) AS avg_ms
                """)
                .query((rs, i) -> new Totals(rs.getLong("users"), rs.getLong("users7"), rs.getLong("users30"),
                        rs.getLong("google_users"), rs.getLong("active7"), rs.getLong("exams"),
                        rs.getLong("finished"), rs.getLong("exams7"), intOrNull(rs, "avg_score"),
                        rs.getLong("answered"), rs.getLong("avg_ms")))
                .single();

        List<DailyPoint> daily = jdbc.sql("""
                WITH days AS (
                  SELECT generate_series((now() AT TIME ZONE '%1$s')::date - 29,
                                         (now() AT TIME ZONE '%1$s')::date, interval '1 day')::date AS d)
                SELECT d,
                       (SELECT count(*) FROM app_user u WHERE (u.created_at AT TIME ZONE '%1$s')::date = d) AS signups,
                       (SELECT count(*) FROM exam e     WHERE (e.started_at AT TIME ZONE '%1$s')::date = d) AS exams
                  FROM days ORDER BY d
                """.formatted(TZ))
                .query((rs, i) -> new DailyPoint(rs.getDate("d").toLocalDate(), rs.getLong("signups"),
                        rs.getLong("exams")))
                .list();

        List<ScoreBucket> scores = jdbc.sql("""
                WITH b(label, lo, hi) AS (VALUES ('0–39', 0, 39), ('40–59', 40, 59), ('60–79', 60, 79),
                                                 ('80–99', 80, 99), ('100', 100, 100))
                SELECT b.label, b.lo, b.hi,
                       (SELECT count(*) FROM exam e
                         WHERE e.finished_at IS NOT NULL
                           AND round(e.correct_count * 100.0 / e.question_count) BETWEEN b.lo AND b.hi) AS n
                  FROM b ORDER BY b.lo
                """)
                .query((rs, i) -> new ScoreBucket(rs.getString("label"), rs.getInt("lo"), rs.getInt("hi"),
                        rs.getLong("n")))
                .list();

        return new Overview(totals, daily, scores, topicStats(0L),
                userRows("", "createdAt", false, 0, 6),
                userRows("", "examCount", false, 0, 6).stream().filter(u -> u.examCount() > 0).toList());
    }

    @Transactional
    public Page<UserRow> users(String q, String sort, String dir, int page, int size) {
        expiry.finishExpired();
        int p = Math.max(0, page);
        int s = Math.clamp(size, 1, 100);
        String pattern = likePattern(q);
        long total = jdbc.sql("SELECT count(*) FROM app_user u " + USER_SEARCH)
                .param("q", pattern).query(Long.class).single();
        return new Page<>(userRows(pattern, sort, "asc".equalsIgnoreCase(dir), p, s), total, p, s);
    }

    @Transactional
    public UserDetail user(Long id) {
        expiry.finishExpired();
        UserRow row = jdbc.sql(USER_SELECT + " WHERE u.id = :id")
                .param("id", id)
                .query(AdminService::userRow)
                .optional()
                .orElseThrow(() -> ApiException.notFound("Üye bulunamadı."));
        return new UserDetail(row, examService.list(id), topicStats(id));
    }

    @Transactional
    public Page<ExamRow> exams(String q, String status, int page, int size) {
        expiry.finishExpired();
        int p = Math.max(0, page);
        int s = Math.clamp(size, 1, 100);
        String st = status == null ? "ALL" : status.toUpperCase(Locale.ROOT);
        String where = """
                 WHERE lower(u.username) LIKE :q ESCAPE '\\'
                   AND (:status = 'ALL'
                        OR (:status = 'FINISHED' AND e.finished_at IS NOT NULL)
                        OR (:status = 'IN_PROGRESS' AND e.finished_at IS NULL))
                """;
        String pattern = likePattern(q);
        long total = jdbc.sql("SELECT count(*) FROM exam e JOIN app_user u ON u.id = e.user_id " + where)
                .param("q", pattern).param("status", st).query(Long.class).single();
        List<ExamRow> items = jdbc.sql("""
                SELECT e.id, u.id AS user_id, u.username, e.grade, e.subject, ft.code AS from_code, ft.title AS from_title,
                       tt.code AS to_code, tt.title AS to_title,
                       e.question_count, e.started_at, e.finished_at, e.correct_count, e.wrong_count, e.empty_count,
                       (SELECT coalesce(sum(time_spent_ms), 0) FROM exam_question WHERE exam_id = e.id) AS total_ms,
                       (SELECT string_agg(p.subject, ',' ORDER BY p.part_order) FROM exam_part p WHERE p.exam_id = e.id) AS part_subjects
                  FROM exam e
                  JOIN app_user u ON u.id = e.user_id
                  LEFT JOIN topic ft ON ft.id = e.from_topic_id
                  LEFT JOIN topic tt ON tt.id = e.to_topic_id
                """ + where + " ORDER BY e.started_at DESC, e.id DESC LIMIT :limit OFFSET :offset")
                .param("q", pattern).param("status", st).param("limit", s).param("offset", p * s)
                .query((rs, i) -> {
                    Integer correct = intOrNull(rs, "correct_count");
                    int count = rs.getInt("question_count");
                    String parts = rs.getString("part_subjects");
                    List<String> partTitles = parts == null ? List.of()
                            : java.util.Arrays.stream(parts.split(",")).map(CurriculumController::subjectTitle).toList();
                    return new ExamRow(rs.getLong("id"), rs.getLong("user_id"), rs.getString("username"),
                            rs.getInt("grade"), rs.getString("subject"),
                            CurriculumController.subjectTitle(rs.getString("subject")),
                            "KARMA".equals(rs.getString("subject")), partTitles, rs.getString("from_code"),
                            rs.getString("from_title"), rs.getString("to_code"), rs.getString("to_title"), count, instant(rs, "started_at"), instant(rs, "finished_at"),
                            correct, intOrNull(rs, "wrong_count"), intOrNull(rs, "empty_count"),
                            correct == null ? null : Math.round(correct * 100f / count), rs.getLong("total_ms"));
                })
                .list();
        return new Page<>(items, total, p, s);
    }

    @Transactional
    public ExamDetail exam(Long id) {
        var view = examService.adminGet(id);
        Long userId = examService.ownerOf(id);
        var u = users.findById(userId).orElseThrow(() -> ApiException.notFound("Üye bulunamadı."));
        return new ExamDetail(new UserRef(u.getId(), u.getUsername(), u.getDisplayName()), view);
    }

    private List<UserRow> userRows(String pattern, String sort, boolean asc, int page, int size) {
        String column = USER_SORTS.getOrDefault(sort, "u.created_at");
        String sql = USER_SELECT + USER_SEARCH
                + " ORDER BY " + column + (asc ? " ASC" : " DESC") + " NULLS LAST, u.id DESC"
                + " LIMIT :limit OFFSET :offset";
        return jdbc.sql(sql)
                .param("q", pattern.isEmpty() ? "%" : pattern)
                .param("limit", size)
                .param("offset", page * size)
                .query(AdminService::userRow)
                .list();
    }

    private List<TopicStat> topicStats(long userId) {
        return jdbc.sql(TOPIC_STATS)
                .param("userId", userId)
                .query((rs, i) -> new TopicStat(rs.getString("code"), rs.getString("title"), rs.getInt("grade"),
                        rs.getString("subject"), CurriculumController.subjectTitle(rs.getString("subject")), rs.getInt("theme"),
                        rs.getLong("asked"), rs.getLong("correct"), rs.getLong("empty"), rs.getLong("avg_ms")))
                .list();
    }

    private static UserRow userRow(ResultSet rs, int i) throws SQLException {
        return new UserRow(rs.getLong("id"), rs.getString("username"), rs.getString("email"),
                rs.getString("display_name"), rs.getString("role"), rs.getBoolean("has_password"),
                rs.getBoolean("has_google"), instant(rs, "created_at"), instant(rs, "last_login_at"),
                rs.getLong("exam_count"), rs.getLong("finished_count"), intOrNull(rs, "avg_score"),
                intOrNull(rs, "best_score"), instant(rs, "last_exam_at"), rs.getLong("total_ms"));
    }

    private static String likePattern(String q) {
        if (q == null || q.isBlank()) {
            return "%";
        }
        String escaped = q.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static Instant instant(ResultSet rs, String col) throws SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toInstant();
    }

    private static Integer intOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }
}
