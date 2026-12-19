package im.sinav.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import im.sinav.api.exam.ExamResultMailJob;
import im.sinav.api.mail.MailMessage;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** E-posta doğrulama, sonuç maili ve sonuç maillerini kapatma (#27). */
@SpringBootTest(properties = "sinavim.admin.users=Yonetici, someone@example.com")
@Import({ EmbeddedPostgresConfig.class, RecordingMailGateway.Config.class })
class EmailFlowIntegrationTest {

    private static final Pattern VERIFY_TOKEN = Pattern.compile("/dogrula\\?token=([A-Za-z0-9_-]+)");
    private static final Pattern UNSUBSCRIBE = Pattern.compile("/abonelik-iptal\\?u=(\\d+)&s=([A-Za-z0-9_-]+)");

    @Autowired
    WebApplicationContext ctx;
    @Autowired
    RecordingMailGateway mails;
    @Autowired
    ExamResultMailJob resultMails;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    JavaMailSenderImpl mailSender;

    MockMvc mvc;
    final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(ctx).apply(springSecurity()).build();
        mails.setFailing(false);
    }

    JsonNode call(MockHttpServletRequestBuilder req, String token, Object body, ResultMatcher expected)
            throws Exception {
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        String out = mvc.perform(req).andExpect(expected).andReturn().getResponse().getContentAsString();
        return out.isEmpty() ? null : json.readTree(out);
    }

    String register(String username, String email) throws Exception {
        return call(post("/api/auth/register"), null,
                Map.of("username", username, "email", email, "password", "gizli123"), status().isOk())
                .get("token").asString();
    }

    String verifyToken(MailMessage m) {
        Matcher matcher = VERIFY_TOKEN.matcher(m.text());
        assertThat(matcher.find()).as("doğrulama bağlantısı").isTrue();
        return matcher.group(1);
    }

    /** Kaydolur ve maildeki bağlantıyla adresi doğrular; oturum token'ını döner. */
    String registerVerified(String username, String email) throws Exception {
        String token = register(username, email);
        List<MailMessage> sent = mails.await(email, 1);
        call(post("/api/auth/verify-email"), null, Map.of("token", verifyToken(sent.getLast())), status().isOk());
        return token;
    }

    /** 3. sınıf matematikten 10 soruluk sınav açar, ilk soruyu cevaplar ve bitirir. */
    long finishedExam(String token) throws Exception {
        JsonNode course = call(get("/api/curriculum?grade=3&subject=MATEMATIK"), null, null, status().isOk());
        long from = course.get("themes").get(0).get("topics").get(0).get("id").asLong();
        long to = course.get("themes").get(1).get("topics").get(0).get("id").asLong();
        JsonNode exam = call(post("/api/exams"), token,
                Map.of("fromTopicId", from, "toTopicId", to, "questionCount", 10), status().isCreated());
        long id = exam.get("id").asLong();
        call(put("/api/exams/" + id + "/answers"), token, Map.of("position", 1, "selectedIndex", 0), status().isOk());
        call(post("/api/exams/" + id + "/finish"), token, null, status().isOk());
        return id;
    }

    /** Message-Id ve SMTP tanıtımı container kimliği yerine alan adını kullanır (#29). */
    @Test
    void messageIdUsesMailDomain() throws Exception {
        assertThat(mailSender.getJavaMailProperties().getProperty("mail.smtp.localhost")).isEqualTo("sinav.im");

        MimeMessage mime = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
        helper.setFrom("Sınavım Bildirim <bildirim@sinav.im>");
        helper.setTo("ogrenci@example.com");
        helper.setSubject("Deneme");
        helper.setText("düz metin", "<p>html</p>");
        mime.saveChanges();
        assertThat(mime.getMessageID()).startsWith("<").endsWith("@sinav.im>");
    }

    @Test
    void registrationSendsVerificationMail() throws Exception {
        String email = "defne.dogrula@example.com";
        String token = register("defne_d", email);

        List<MailMessage> sent = mails.await(email, 1);
        assertThat(sent).hasSize(1);
        MailMessage m = sent.getFirst();
        assertThat(m.subject()).contains("doğrula");
        assertThat(m.html()).contains("/dogrula?token=").contains("defne_d");
        assertThat(call(get("/api/auth/me"), token, null, status().isOk()).get("emailVerified").asBoolean()).isFalse();

        // Hemen yeniden istemek sıklık sınırına takılır
        call(post("/api/auth/resend-verification"), token, null, status().isTooManyRequests());

        String verify = verifyToken(m);
        JsonNode ok = call(post("/api/auth/verify-email"), null, Map.of("token", verify), status().isOk());
        assertThat(ok.get("email").asString()).isEqualTo(email);
        JsonNode me = call(get("/api/auth/me"), token, null, status().isOk());
        assertThat(me.get("emailVerified").asBoolean()).isTrue();
        assertThat(me.get("resultEmails").asBoolean()).isTrue();

        // Bağlantı tek kullanımlıktır; doğrulanmış hesap yeni bağlantı istemez
        call(post("/api/auth/verify-email"), null, Map.of("token", verify), status().isBadRequest());
        call(post("/api/auth/verify-email"), null, Map.of("token", "uydurma-token"), status().isBadRequest());
        call(post("/api/auth/resend-verification"), token, null, status().isConflict());
        call(post("/api/auth/resend-verification"), null, null, status().isUnauthorized());
    }

    @Test
    void expiredVerificationLinkIsRejected() throws Exception {
        String email = "kerem.sure@example.com";
        String token = register("kerem_s", email);
        String verify = verifyToken(mails.await(email, 1).getFirst());
        jdbc.sql("""
                UPDATE email_verification SET expires_at = now() - INTERVAL '1 minute', created_at = now() - INTERVAL '1 day'
                 WHERE user_id = (SELECT id FROM app_user WHERE email = :email)
                """).param("email", email).update();
        call(post("/api/auth/verify-email"), null, Map.of("token", verify), status().isBadRequest());

        // Süresi dolunca yeni bağlantı istenebilir ve yeni bağlantı çalışır
        call(post("/api/auth/resend-verification"), token, null, status().isNoContent());
        List<MailMessage> sent = mails.await(email, 2);
        assertThat(sent).hasSize(2);
        call(post("/api/auth/verify-email"), null, Map.of("token", verifyToken(sent.getLast())), status().isOk());
        assertThat(call(get("/api/auth/me"), token, null, status().isOk()).get("emailVerified").asBoolean()).isTrue();
    }

    @Test
    void resultMailIsSentOnceToVerifiedUser() throws Exception {
        String email = "can.sonuc@example.com";
        String token = registerVerified("can_sonuc", email);
        long examId = finishedExam(token);

        resultMails.sendPending();
        resultMails.sendPending();
        List<MailMessage> results = mails.to(email).stream().filter(m -> m.subject().startsWith("Sınav sonucun")).toList();
        assertThat(results).hasSize(1);
        MailMessage m = results.getFirst();
        assertThat(m.subject()).contains("3. sınıf Matematik");
        assertThat(m.html()).contains("/sinav/" + examId).contains("Doğru").contains("/abonelik-iptal?u=");
        assertThat(m.text()).contains("/sinav/" + examId).contains("Başarı: %");
        assertThat(jdbc.sql("SELECT result_mailed_at IS NOT NULL FROM exam WHERE id = :id").param("id", examId)
                .query(Boolean.class).single()).isTrue();
    }

    @Test
    void failedResultMailIsRetried() throws Exception {
        String email = "ece.tekrar@example.com";
        String token = registerVerified("ece_tekrar", email);
        long examId = finishedExam(token);

        mails.setFailing(true);
        resultMails.sendPending();
        assertThat(jdbc.sql("SELECT result_mailed_at IS NULL FROM exam WHERE id = :id").param("id", examId)
                .query(Boolean.class).single()).as("gönderilemeyen sınav tekrar denenmek üzere bırakılır").isTrue();

        mails.setFailing(false);
        resultMails.sendPending();
        assertThat(mails.to(email).stream().filter(m -> m.subject().startsWith("Sınav sonucun"))).hasSize(1);
    }

    @Test
    void noResultMailForUnverifiedOrOptedOutUsers() throws Exception {
        String unverified = "mert.dogrulamadi@example.com";
        String t1 = register("mert_d", unverified);
        long e1 = finishedExam(t1);

        String optedOut = "selin.kapatti@example.com";
        String t2 = registerVerified("selin_k", optedOut);
        JsonNode me = call(put("/api/auth/me/preferences"), t2, Map.of("resultEmails", false), status().isOk());
        assertThat(me.get("resultEmails").asBoolean()).isFalse();
        long e2 = finishedExam(t2);

        resultMails.sendPending();
        assertThat(mails.to(unverified).stream().filter(m -> m.subject().startsWith("Sınav sonucun"))).isEmpty();
        assertThat(mails.to(optedOut).stream().filter(m -> m.subject().startsWith("Sınav sonucun"))).isEmpty();
        // İşaretlenir; adres sonradan doğrulansa da eski sınav için toplu mail gitmez
        for (long id : new long[] { e1, e2 }) {
            assertThat(jdbc.sql("SELECT result_mailed_at IS NOT NULL FROM exam WHERE id = :id").param("id", id)
                    .query(Boolean.class).single()).isTrue();
        }
    }

    @Test
    void unsubscribeLinkTurnsOffResultMails() throws Exception {
        String email = "ada.iptal@example.com";
        String token = registerVerified("ada_iptal", email);
        finishedExam(token);
        resultMails.sendPending();
        MailMessage result = mails.to(email).stream().filter(m -> m.subject().startsWith("Sınav sonucun"))
                .findFirst().orElseThrow();
        Matcher link = UNSUBSCRIBE.matcher(result.text());
        assertThat(link.find()).isTrue();
        long userId = Long.parseLong(link.group(1));

        call(post("/api/auth/unsubscribe"), null, Map.of("u", userId, "s", "yanlis-imza"), status().isBadRequest());
        call(post("/api/auth/unsubscribe"), null, Map.of("u", userId + 1, "s", link.group(2)), status().isBadRequest());
        assertThat(call(get("/api/auth/me"), token, null, status().isOk()).get("resultEmails").asBoolean()).isTrue();

        call(post("/api/auth/unsubscribe"), null, Map.of("u", userId, "s", link.group(2)), status().isNoContent());
        assertThat(call(get("/api/auth/me"), token, null, status().isOk()).get("resultEmails").asBoolean()).isFalse();

        finishedExam(token);
        resultMails.sendPending();
        assertThat(mails.to(email).stream().filter(m -> m.subject().startsWith("Sınav sonucun"))).hasSize(1);
    }
}
