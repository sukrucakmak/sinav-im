package im.sinav.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "sinavim.admin.users=Yonetici, someone@example.com")
@Import({ EmbeddedPostgresConfig.class, RecordingMailGateway.Config.class })
class ExamFlowIntegrationTest {

    @Autowired
    WebApplicationContext ctx;

    MockMvc mvc;
    final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(ctx).apply(springSecurity()).build();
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

    @Test
    void curriculumIsSeeded() throws Exception {
        JsonNode course = call(get("/api/curriculum?grade=3"), null, null, status().isOk());
        assertThat(course.get("themes").size()).isEqualTo(6);
        int topics = 0;
        for (JsonNode th : course.get("themes")) {
            topics += th.get("topics").size();
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isGreaterThanOrEqualTo(10);
            }
        }
        assertThat(topics).isEqualTo(33);

        JsonNode grade4 = call(get("/api/curriculum?grade=4"), null, null, status().isOk());
        assertThat(grade4.get("themes").size()).isEqualTo(7);
        int topics4 = 0;
        for (JsonNode th : grade4.get("themes")) {
            topics4 += th.get("topics").size();
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isEqualTo(12);
            }
        }
        assertThat(topics4).isEqualTo(34);
    }

    @Test
    void coursesListAndScienceExam() throws Exception {
        JsonNode courses = call(get("/api/curriculum/courses"), null, null, status().isOk());
        JsonNode math3 = null, science3 = null, life3 = null, turkish3 = null, english3 = null;
        for (JsonNode c : courses) {
            if (c.get("grade").asInt() != 3) continue;
            switch (c.get("subject").asString()) {
                case "MATEMATIK" -> math3 = c;
                case "FEN_BILIMLERI" -> science3 = c;
                case "HAYAT_BILGISI" -> life3 = c;
                case "TURKCE" -> turkish3 = c;
                case "INGILIZCE" -> english3 = c;
                default -> { }
            }
        }
        assertThat(math3).isNotNull();
        assertThat(math3.get("available").asBoolean()).isTrue();
        assertThat(science3).isNotNull();
        assertThat(science3.get("subjectTitle").asString()).isEqualTo("Fen Bilimleri");
        assertThat(science3.get("topicCount").asLong()).isEqualTo(20);
        assertThat(science3.get("questionCount").asLong()).isEqualTo(240);
        assertThat(science3.get("available").asBoolean()).isTrue();
        assertThat(life3).isNotNull();
        assertThat(life3.get("subjectTitle").asString()).isEqualTo("Hayat Bilgisi");
        assertThat(life3.get("topicCount").asLong()).isEqualTo(20);
        assertThat(life3.get("questionCount").asLong()).isEqualTo(240);
        assertThat(life3.get("available").asBoolean()).isTrue();
        JsonNode life = call(get("/api/curriculum?grade=3&subject=HAYAT_BILGISI"), null, null, status().isOk());
        assertThat(life.get("themes").size()).isEqualTo(6);
        for (JsonNode th : life.get("themes")) {
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("code").asString()).startsWith("HB.3.");
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isEqualTo(12);
            }
        }
        assertThat(turkish3).isNotNull();
        assertThat(turkish3.get("subjectTitle").asString()).isEqualTo("Türkçe");
        assertThat(turkish3.get("topicCount").asLong()).isEqualTo(24);
        assertThat(turkish3.get("questionCount").asLong()).isEqualTo(288);
        assertThat(turkish3.get("available").asBoolean()).isTrue();
        JsonNode turkish = call(get("/api/curriculum?grade=3&subject=TURKCE"), null, null, status().isOk());
        assertThat(turkish.get("themes").size()).isEqualTo(8);
        for (JsonNode th : turkish.get("themes")) {
            assertThat(th.get("topics").size()).isEqualTo(3);
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("code").asString()).startsWith("T.3.");
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isEqualTo(12);
            }
        }
        assertThat(english3).isNotNull();
        assertThat(english3.get("subjectTitle").asString()).isEqualTo("İngilizce");
        assertThat(english3.get("topicCount").asLong()).isEqualTo(18);
        assertThat(english3.get("questionCount").asLong()).isEqualTo(216);
        assertThat(english3.get("available").asBoolean()).isTrue();
        JsonNode english = call(get("/api/curriculum?grade=3&subject=INGILIZCE"), null, null, status().isOk());
        assertThat(english.get("themes").size()).isEqualTo(6);
        for (JsonNode th : english.get("themes")) {
            assertThat(th.get("topics").size()).isEqualTo(3);
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("code").asString()).matches("ENG\\.3\\.[1-6]\\.(V1|G1|R3)");
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isEqualTo(12);
            }
        }

        JsonNode course = call(get("/api/curriculum?grade=3&subject=FEN_BILIMLERI"), null, null, status().isOk());
        assertThat(course.get("subjectTitle").asString()).isEqualTo("Fen Bilimleri");
        assertThat(course.get("themes").size()).isEqualTo(8);
        int topics = 0;
        for (JsonNode th : course.get("themes")) {
            topics += th.get("topics").size();
            for (JsonNode t : th.get("topics")) {
                assertThat(t.get("code").asString()).startsWith("FB.3.");
                assertThat(t.get("questionCount").asLong()).as(t.get("code").asString()).isEqualTo(12);
            }
        }
        assertThat(topics).isEqualTo(20);

        String token = call(post("/api/auth/register"), null,
                java.util.Map.of("username", "deniz_fen", "email", "deniz.fen@example.com", "password", "gizli123"),
                status().isOk()).get("token").asString();
        long from = course.get("themes").get(0).get("topics").get(0).get("id").asLong();
        long to = course.get("themes").get(7).get("topics").get(2).get("id").asLong();
        JsonNode exam = call(post("/api/exams"), token,
                java.util.Map.of("fromTopicId", from, "toTopicId", to, "questionCount", 20), status().isCreated());
        assertThat(exam.get("subject").asString()).isEqualTo("FEN_BILIMLERI");
        assertThat(exam.get("subjectTitle").asString()).isEqualTo("Fen Bilimleri");
        assertThat(exam.get("questions").size()).isEqualTo(20);
        for (JsonNode q : exam.get("questions")) {
            assertThat(q.get("topicCode").asString()).startsWith("FB.3.");
        }

        // Fen ile matematik konusu tek sınavda karışamaz
        JsonNode math = call(get("/api/curriculum?grade=3"), null, null, status().isOk());
        long mathTopic = math.get("themes").get(0).get("topics").get(0).get("id").asLong();
        call(post("/api/exams"), token,
                java.util.Map.of("fromTopicId", from, "toTopicId", mathTopic, "questionCount", 10),
                status().isBadRequest());
        assertThat(call(get("/api/exams"), token, null, status().isOk()).get(0).get("subjectTitle").asString())
                .isEqualTo("Fen Bilimleri");
    }

    @Test
    void mixedExamAcrossSubjects() throws Exception {
        String token = call(post("/api/auth/register"), null,
                java.util.Map.of("username", "ayse_karma", "email", "ayse.karma@example.com", "password", "gizli123"),
                status().isOk()).get("token").asString();

        JsonNode preview = call(get("/api/exams/distribution?grade=3&subjects=HAYAT_BILGISI,TURKCE,FEN_BILIMLERI,MATEMATIK&questionCount=10"),
                token, null, status().isOk());
        assertThat(preview.size()).isEqualTo(4);
        String[] order = { "TURKCE", "MATEMATIK", "FEN_BILIMLERI", "HAYAT_BILGISI" };
        int[] expected = { 3, 3, 2, 2 };
        for (int i = 0; i < 4; i++) {
            assertThat(preview.get(i).get("subject").asString()).isEqualTo(order[i]);
            assertThat(preview.get(i).get("min").asInt()).isEqualTo(expected[i]);
            assertThat(preview.get(i).get("max").asInt()).isEqualTo(expected[i]);
        }
        JsonNode five = call(get("/api/exams/distribution?grade=3&subjects=TURKCE,MATEMATIK,FEN_BILIMLERI,HAYAT_BILGISI,INGILIZCE&questionCount=10"),
                token, null, status().isOk());
        assertThat(five.get(4).get("min").asInt()).isEqualTo(1);
        assertThat(five.get(4).get("max").asInt()).isEqualTo(2);

        JsonNode turkish = call(get("/api/curriculum?grade=3&subject=TURKCE"), null, null, status().isOk());
        long tFrom = turkish.get("themes").get(0).get("topics").get(0).get("id").asLong();
        long tTo = turkish.get("themes").get(1).get("topics").get(2).get("id").asLong();
        var parts = java.util.List.of(
                java.util.Map.of("subject", "MATEMATIK"),
                java.util.Map.of("subject", "TURKCE", "fromTopicId", tFrom, "toTopicId", tTo),
                java.util.Map.of("subject", "FEN_BILIMLERI"),
                java.util.Map.of("subject", "HAYAT_BILGISI"));
        JsonNode exam = call(post("/api/exams"), token,
                java.util.Map.of("grade", 3, "questionCount", 20, "parts", parts), status().isCreated());
        assertThat(exam.get("mixed").asBoolean()).isTrue();
        assertThat(exam.get("subjectTitle").asString()).isEqualTo("Karışık");
        assertThat(exam.get("questions").size()).isEqualTo(20);
        assertThat(exam.get("durationSeconds").asInt()).isEqualTo(20 * 90);
        assertThat(exam.get("parts").size()).isEqualTo(4);
        int[] counts = { 6, 6, 4, 4 };
        for (int i = 0; i < 4; i++) {
            assertThat(exam.get("parts").get(i).get("subject").asString()).isEqualTo(order[i]);
            assertThat(exam.get("parts").get(i).get("questionCount").asInt()).isEqualTo(counts[i]);
        }
        // Sorular ders ders gruplanır; Türkçe soruları seçilen aralıktan (1. ve 2. tema) gelir
        StringBuilder seq = new StringBuilder();
        for (JsonNode q : exam.get("questions")) {
            String subject = q.get("subject").asString();
            if (seq.isEmpty() || !seq.toString().endsWith(subject + ";")) {
                seq.append(subject).append(';');
            }
            if (subject.equals("TURKCE")) {
                assertThat(q.get("topicCode").asString()).matches("T\\.3\\.[12]\\..*");
            }
        }
        assertThat(seq.toString()).isEqualTo("TURKCE;MATEMATIK;FEN_BILIMLERI;HAYAT_BILGISI;");

        long id = exam.get("id").asLong();
        call(put("/api/exams/" + id + "/answers"), token,
                java.util.Map.of("position", 1, "selectedIndex", 0, "timeSpentDeltaMs", 1000), status().isOk());
        JsonNode done = call(post("/api/exams/" + id + "/finish"), token, null, status().isOk());
        int answered = 0;
        for (JsonNode p : done.get("parts")) {
            JsonNode r = p.get("result");
            assertThat(r.get("correct").asInt() + r.get("wrong").asInt() + r.get("empty").asInt())
                    .isEqualTo(p.get("questionCount").asInt());
            answered += r.get("correct").asInt() + r.get("wrong").asInt();
        }
        assertThat(answered).isEqualTo(1);
        JsonNode list = call(get("/api/exams"), token, null, status().isOk());
        assertThat(list.get(0).get("mixed").asBoolean()).isTrue();
        assertThat(list.get(0).get("parts").size()).isEqualTo(4);

        // Hatalı istekler: tek ders, 15 soru, aynı ders iki kez, hazır olmayan ders
        call(post("/api/exams"), token, java.util.Map.of("grade", 3, "questionCount", 10,
                "parts", java.util.List.of(java.util.Map.of("subject", "TURKCE"))), status().isBadRequest());
        call(post("/api/exams"), token, java.util.Map.of("grade", 3, "questionCount", 15, "parts", parts),
                status().isBadRequest());
        call(post("/api/exams"), token, java.util.Map.of("grade", 3, "questionCount", 10, "parts", java.util.List.of(
                java.util.Map.of("subject", "TURKCE"), java.util.Map.of("subject", "TURKCE"))), status().isBadRequest());
        call(post("/api/exams"), token, java.util.Map.of("grade", 4, "questionCount", 10, "parts", java.util.List.of(
                java.util.Map.of("subject", "MATEMATIK"), java.util.Map.of("subject", "INGILIZCE"))), status().isBadRequest());
        // Türkçe ve İngilizce, 30 soru: Türkçe payı 18; tek konudaki 12 soru yetmez
        long oneTopic = turkish.get("themes").get(0).get("topics").get(0).get("id").asLong();
        JsonNode err = call(post("/api/exams"), token, java.util.Map.of("grade", 3, "questionCount", 30, "parts", java.util.List.of(
                java.util.Map.of("subject", "TURKCE", "fromTopicId", oneTopic, "toTopicId", oneTopic),
                java.util.Map.of("subject", "INGILIZCE"))), status().isBadRequest());
        assertThat(err.toString()).contains("Türkçe");
    }

    @Test
    void registerLoginAndTakeExam() throws Exception {
        call(post("/api/exams"), null, java.util.Map.of(), status().isUnauthorized());

        var reg = java.util.Map.of("username", "elif_3a", "email", "elif@example.com", "password", "gizli123");
        call(post("/api/auth/register"), null, reg, status().isOk());
        call(post("/api/auth/register"), null, reg, status().isConflict());
        call(post("/api/auth/register"), null,
                java.util.Map.of("username", "x", "email", "bad", "password", "1"), status().isBadRequest());
        call(post("/api/auth/login"), null, java.util.Map.of("login", "elif_3a", "password", "yanlis"),
                status().isUnauthorized());
        String token = call(post("/api/auth/login"), null,
                java.util.Map.of("login", "ELIF@example.com", "password", "gizli123"), status().isOk())
                .get("token").asString();
        assertThat(call(get("/api/auth/me"), token, null, status().isOk()).get("username").asString())
                .isEqualTo("elif_3a");

        JsonNode course = call(get("/api/curriculum?grade=3"), null, null, status().isOk());
        long from = course.get("themes").get(0).get("topics").get(0).get("id").asLong();
        long to = course.get("themes").get(1).get("topics").get(2).get("id").asLong();

        call(post("/api/exams"), token, java.util.Map.of("fromTopicId", from, "toTopicId", to, "questionCount", 15),
                status().isBadRequest());
        JsonNode exam = call(post("/api/exams"), token,
                java.util.Map.of("fromTopicId", to, "toTopicId", from, "questionCount", 20), status().isCreated());
        long id = exam.get("id").asLong();
        assertThat(exam.get("status").asString()).isEqualTo("IN_PROGRESS");
        assertThat(exam.get("questions").size()).isEqualTo(20);
        assertThat(exam.get("durationSeconds").asInt()).isEqualTo(20 * 90);
        assertThat(exam.get("questions").get(0).get("correctIndex").isNull()).isTrue();

        call(put("/api/exams/" + id + "/answers"), token,
                java.util.Map.of("position", 1, "selectedIndex", 0, "timeSpentDeltaMs", 4200), status().isOk());
        call(put("/api/exams/" + id + "/answers"), token,
                java.util.Map.of("position", 2, "selectedIndex", 1, "timeSpentDeltaMs", 3000), status().isOk());
        JsonNode t = call(post("/api/exams/" + id + "/time"), token,
                java.util.Map.of("position", 1, "timeSpentDeltaMs", 800), status().isOk());
        assertThat(t.get("questions").get(0).get("timeSpentMs").asLong()).isEqualTo(5000);

        JsonNode done = call(post("/api/exams/" + id + "/finish"), token, null, status().isOk());
        assertThat(done.get("status").asString()).isEqualTo("FINISHED");
        JsonNode r = done.get("result");
        assertThat(r.get("correct").asInt() + r.get("wrong").asInt()).isEqualTo(2);
        assertThat(r.get("empty").asInt()).isEqualTo(18);
        assertThat(done.get("questions").get(0).get("correctIndex").isNull()).isFalse();

        JsonNode list = call(get("/api/exams"), token, null, status().isOk());
        assertThat(list.size()).isEqualTo(1);

        // Başka kullanıcı bu sınavı göremez
        String other = call(post("/api/auth/register"), null,
                java.util.Map.of("username", "can", "email", "can@example.com", "password", "gizli123"),
                status().isOk()).get("token").asString();
        call(get("/api/exams/" + id), other, null, status().isNotFound());
    }

    @Test
    void adminPanelIsRestrictedAndReportsStats() throws Exception {
        call(get("/api/admin/overview"), null, null, status().isUnauthorized());

        JsonNode adminReg = call(post("/api/auth/register"), null,
                java.util.Map.of("username", "yonetici", "email", "yonetici@example.com", "password", "gizli123"),
                status().isOk());
        assertThat(adminReg.get("user").get("role").asString()).isEqualTo("ADMIN");
        String admin = adminReg.get("token").asString();

        JsonNode studentReg = call(post("/api/auth/register"), null,
                java.util.Map.of("username", "zeynep_4b", "email", "zeynep@example.com", "password", "gizli123"),
                status().isOk());
        assertThat(studentReg.get("user").get("role").asString()).isEqualTo("USER");
        String student = studentReg.get("token").asString();
        call(get("/api/admin/overview"), student, null, status().isForbidden());
        call(get("/api/admin/users"), student, null, status().isForbidden());

        JsonNode course = call(get("/api/curriculum?grade=3"), null, null, status().isOk());
        long topic = course.get("themes").get(0).get("topics").get(0).get("id").asLong();
        long finishedId = call(post("/api/exams"), student,
                java.util.Map.of("fromTopicId", topic, "toTopicId", topic, "questionCount", 10), status().isCreated())
                .get("id").asLong();
        call(put("/api/exams/" + finishedId + "/answers"), student,
                java.util.Map.of("position", 1, "selectedIndex", 0, "timeSpentDeltaMs", 6000), status().isOk());
        call(post("/api/exams/" + finishedId + "/finish"), student, null, status().isOk());
        long openId = call(post("/api/exams"), student,
                java.util.Map.of("fromTopicId", topic, "toTopicId", topic, "questionCount", 10), status().isCreated())
                .get("id").asLong();

        JsonNode overview = call(get("/api/admin/overview"), admin, null, status().isOk());
        assertThat(overview.get("totals").get("users").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(overview.get("totals").get("finishedExams").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(overview.get("daily").size()).isEqualTo(30);
        assertThat(overview.get("daily").get(29).get("exams").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(overview.get("scores").size()).isEqualTo(5);
        assertThat(overview.get("topics").size()).isGreaterThanOrEqualTo(1);

        JsonNode users = call(get("/api/admin/users?q=ZEYNEP"), admin, null, status().isOk());
        assertThat(users.get("total").asLong()).isEqualTo(1);
        JsonNode row = users.get("items").get(0);
        assertThat(row.get("examCount").asLong()).isEqualTo(2);
        assertThat(row.get("finishedCount").asLong()).isEqualTo(1);
        assertThat(row.get("totalTimeMs").asLong()).isEqualTo(6000);
        assertThat(row.get("hasPassword").asBoolean()).isTrue();
        call(get("/api/admin/users?q=%25_&sort=avgScore&dir=asc&size=500"), admin, null, status().isOk());

        long studentId = row.get("id").asLong();
        JsonNode detail = call(get("/api/admin/users/" + studentId), admin, null, status().isOk());
        assertThat(detail.get("exams").size()).isEqualTo(2);
        assertThat(detail.get("topics").get(0).get("asked").asLong()).isEqualTo(10);
        call(get("/api/admin/users/999999"), admin, null, status().isNotFound());

        JsonNode exams = call(get("/api/admin/exams?q=zeynep&status=IN_PROGRESS"), admin, null, status().isOk());
        assertThat(exams.get("total").asLong()).isEqualTo(1);
        assertThat(exams.get("items").get(0).get("id").asLong()).isEqualTo(openId);

        JsonNode examDetail = call(get("/api/admin/exams/" + openId), admin, null, status().isOk());
        assertThat(examDetail.get("user").get("username").asString()).isEqualTo("zeynep_4b");
        assertThat(examDetail.get("exam").get("status").asString()).isEqualTo("IN_PROGRESS");
        assertThat(examDetail.get("exam").get("questions").get(0).get("correctIndex").isNull()).isFalse();
    }
}
