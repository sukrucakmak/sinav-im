package im.sinav.api.exam;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import im.sinav.api.auth.UnsubscribeLinks;
import im.sinav.api.config.AppProperties;
import im.sinav.api.curriculum.CurriculumController;
import im.sinav.api.exam.ExamDtos.PartView;
import im.sinav.api.exam.ExamDtos.ResultView;
import im.sinav.api.mail.MailGateway;
import im.sinav.api.mail.MailLayout;
import im.sinav.api.mail.MailMessage;
import im.sinav.api.user.User;

/**
 * Biten sınavların sonucunu öğrencinin e-postasına gönderir. Sınav ister öğrenci bitirsin ister süresi dolsun,
 * {@code result_mailed_at} boş olduğu sürece burada ele alınır. Her sınav önce atomik olarak "sahiplenilir";
 * böylece iş aynı anda iki kez çalışsa da bir sınav için tek mail gider.
 */
@Component
public class ExamResultMailJob {

    private static final Logger log = LoggerFactory.getLogger(ExamResultMailJob.class);
    private static final int BATCH = 50;
    private static final ZoneId TR = ZoneId.of("Europe/Istanbul");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm",
            Locale.forLanguageTag("tr-TR"));

    private final JdbcClient jdbc;
    private final ExamRepository exams;
    private final MailGateway mail;
    private final UnsubscribeLinks unsubscribe;
    private final AppProperties props;
    private final TransactionTemplate readTx;

    public ExamResultMailJob(JdbcClient jdbc, ExamRepository exams, MailGateway mail, UnsubscribeLinks unsubscribe,
            AppProperties props, PlatformTransactionManager txManager) {
        this.jdbc = jdbc;
        this.exams = exams;
        this.mail = mail;
        this.unsubscribe = unsubscribe;
        this.props = props;
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
    }

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT45S")
    public void scheduled() {
        sendPending();
    }

    /** Bekleyen sonuç maillerini gönderir; gönderilen mail sayısını döner. */
    public int sendPending() {
        List<Long> ids = jdbc.sql("""
                SELECT id FROM exam
                 WHERE finished_at IS NOT NULL AND result_mailed_at IS NULL
                 ORDER BY finished_at
                 LIMIT :n
                """).param("n", BATCH).query(Long.class).list();
        int sent = 0;
        for (Long id : ids) {
            int claimed = jdbc.sql("UPDATE exam SET result_mailed_at = now() WHERE id = :id AND result_mailed_at IS NULL")
                    .param("id", id).update();
            if (claimed == 0) {
                continue;
            }
            Optional<MailMessage> message = readTx.execute(s -> build(id));
            if (message == null || message.isEmpty()) {
                continue; // Adres doğrulanmamış ya da kullanıcı sonuç maillerini kapatmış: gönderilmeyecek.
            }
            if (mail.send(message.get())) {
                sent++;
            } else {
                // SMTP büyük ihtimalle erişilemiyor: sınavı bir sonraki tura bırak (bir günden eskiyse vazgeç).
                int released = jdbc.sql("""
                        UPDATE exam SET result_mailed_at = NULL
                         WHERE id = :id AND finished_at > now() - INTERVAL '1 day'
                        """).param("id", id).update();
                if (released == 0) {
                    log.warn("Sınav {} sonucu bir gündür gönderilemedi, vazgeçildi.", id);
                }
                break;
            }
        }
        return sent;
    }

    private Optional<MailMessage> build(Long examId) {
        Exam exam = exams.findById(examId).orElse(null);
        if (exam == null || !exam.isFinished()) {
            return Optional.empty();
        }
        User user = exam.getUser();
        if (!user.isEmailVerified() || !user.isResultEmails()) {
            return Optional.empty();
        }
        return Optional.of(message(exam, user));
    }

    private MailMessage message(Exam exam, User user) {
        ResultView r = ExamService.result(exam);
        List<PartView> parts = ExamService.parts(exam, true);
        String name = user.getDisplayName() != null ? user.getDisplayName() : user.getUsername();
        String title = exam.getGrade() + ". sınıf " + (exam.isMixed() ? "karışık sınav"
                : CurriculumController.subjectTitle(exam.getSubject()));
        String when = DATE.format(exam.getFinishedAt().atZone(TR));
        String link = props.mail().link("/sinav/" + exam.getId());
        String unsubscribeLink = unsubscribe.link(user.getId());

        StringBuilder html = new StringBuilder();
        html.append("<p style=\"margin:0 0 12px\">Merhaba ").append(MailLayout.esc(name)).append(",</p>");
        html.append("<p style=\"margin:0 0 20px\">").append(MailLayout.esc(when))
                .append(" tarihinde bitirdiğin <strong>").append(MailLayout.esc(title))
                .append("</strong> sonucun hazır.</p>");
        html.append("""
                <div style="text-align:center;background:#eef2ff;border-radius:12px;padding:18px 12px;margin:0 0 16px">
                  <div style="font-size:13px;color:#4338ca;font-weight:700">BAŞARI</div>
                  <div style="font-size:40px;font-weight:800;color:#312e81;line-height:1.2">%%%d</div>
                  <div style="font-size:14px;color:#334155">%d soru</div>
                </div>
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="border-collapse:collapse;\
                text-align:center;margin:0 0 8px">
                  <tr>
                    <td style="padding:10px 4px;background:#ecfdf5;border-radius:10px 0 0 10px">\
                <div style="font-size:22px;font-weight:800;color:#047857">%d</div>\
                <div style="font-size:13px;color:#065f46">Doğru</div></td>
                    <td style="padding:10px 4px;background:#fef2f2">\
                <div style="font-size:22px;font-weight:800;color:#b91c1c">%d</div>\
                <div style="font-size:13px;color:#991b1b">Yanlış</div></td>
                    <td style="padding:10px 4px;background:#f1f5f9;border-radius:0 10px 10px 0">\
                <div style="font-size:22px;font-weight:800;color:#334155">%d</div>\
                <div style="font-size:13px;color:#475569">Boş</div></td>
                  </tr>
                </table>
                """.formatted(r.score(), exam.getQuestionCount(), r.correct(), r.wrong(), r.empty()));
        if (parts.size() > 1) {
            html.append("""
                    <p style="margin:20px 0 8px;font-weight:700">Derslere göre</p>
                    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" \
                    style="border-collapse:collapse;font-size:14px">
                      <tr style="color:#64748b;text-align:left">
                        <th style="padding:6px 4px;font-weight:600">Ders</th>
                        <th style="padding:6px 4px;font-weight:600;text-align:center">D / Y / B</th>
                        <th style="padding:6px 4px;font-weight:600;text-align:right">Başarı</th>
                      </tr>
                    """);
            for (PartView p : parts) {
                ResultView pr = p.result();
                html.append("""
                          <tr style="border-top:1px solid #e2e8f0">
                            <td style="padding:8px 4px">%s</td>
                            <td style="padding:8px 4px;text-align:center">%d / %d / %d</td>
                            <td style="padding:8px 4px;text-align:right;font-weight:700">%%%d</td>
                          </tr>
                        """.formatted(MailLayout.esc(p.subjectTitle()), pr.correct(), pr.wrong(), pr.empty(),
                        pr.score()));
            }
            html.append("</table>");
        }
        String footer = "Bu maili sinav.im hesabın (" + MailLayout.esc(user.getEmail()) + ") için gönderdik. "
                + "Sınav sonucu maillerini almak istemiyorsan <a href=\"" + MailLayout.esc(unsubscribeLink)
                + "\" style=\"color:#64748b\">buradan kapatabilirsin</a>.";

        StringBuilder text = new StringBuilder();
        text.append("Merhaba ").append(name).append(",\n\n")
                .append(when).append(" tarihinde bitirdiğin ").append(title).append(" sonucun hazır.\n\n")
                .append("Başarı: %").append(r.score()).append(" (").append(exam.getQuestionCount()).append(" soru)\n")
                .append("Doğru: ").append(r.correct()).append("  Yanlış: ").append(r.wrong())
                .append("  Boş: ").append(r.empty()).append('\n');
        if (parts.size() > 1) {
            text.append("\nDerslere göre (D / Y / B, başarı):\n");
            for (PartView p : parts) {
                ResultView pr = p.result();
                text.append("- ").append(p.subjectTitle()).append(": ").append(pr.correct()).append(" / ")
                        .append(pr.wrong()).append(" / ").append(pr.empty()).append(", %").append(pr.score())
                        .append('\n');
            }
        }
        text.append("\nSoruları, doğru cevapları ve çözümleri görmek için: ").append(link).append("\n\n")
                .append("Sınav sonucu maillerini almak istemiyorsan: ").append(unsubscribeLink).append('\n');

        String subject = "Sınav sonucun: " + title + " · %" + r.score();
        return new MailMessage(user.getEmail(), subject,
                MailLayout.html("Sınav sonucun hazır", html.toString(), "Sonuçları ve çözümleri gör", link, footer),
                text.toString());
    }
}
