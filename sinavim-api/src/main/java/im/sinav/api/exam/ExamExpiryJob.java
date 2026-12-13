package im.sinav.api.exam;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Süresi dolduğu hâlde kimsenin açmadığı sınavları bitirir ve sonuçlarını hesaplar.
 * Böylece yönetim panelindeki istatistikler, öğrenci sınavı yarıda bırakmış olsa da tutarlı kalır.
 */
@Component
public class ExamExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ExamExpiryJob.class);

    private static final String FINISH_EXPIRED = """
            UPDATE exam e
               SET finished_at   = e.ends_at,
                   correct_count = s.correct,
                   empty_count   = s.empty,
                   wrong_count   = s.total - s.correct - s.empty
              FROM (SELECT eq.exam_id,
                           count(*)                                              AS total,
                           count(*) FILTER (WHERE eq.selected_index = q.answer) AS correct,
                           count(*) FILTER (WHERE eq.selected_index IS NULL)    AS empty
                      FROM exam_question eq
                      JOIN question q ON q.id = eq.question_id
                     GROUP BY eq.exam_id) s
             WHERE s.exam_id = e.id
               AND e.finished_at IS NULL
               AND e.ends_at < now()
            """;

    private final JdbcClient jdbc;

    public ExamExpiryJob(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT30S")
    @Transactional
    public int finishExpired() {
        int n = jdbc.sql(FINISH_EXPIRED).update();
        if (n > 0) {
            log.debug("Süresi dolan {} sınav bitirildi.", n);
        }
        return n;
    }
}
