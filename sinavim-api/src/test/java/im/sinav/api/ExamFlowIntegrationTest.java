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

@SpringBootTest
@Import(EmbeddedPostgresConfig.class)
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
}
