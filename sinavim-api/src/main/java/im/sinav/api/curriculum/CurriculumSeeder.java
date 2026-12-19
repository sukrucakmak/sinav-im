package im.sinav.api.curriculum;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Uygulama açılışında classpath:curriculum/{ders}/ altındaki müfredat ve soru
 * dosyalarını veritabanına senkronize eder. Sorular "id" alanı ile eşleştirilir;
 * dosyadan silinen sorular pasife alınır (geçmiş sınavlar bozulmaz).
 */
@Component
@Order(0)
public class CurriculumSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CurriculumSeeder.class);

    record CurriculumFile(int grade, String subject, String subjectTitle, List<ThemeDef> themes) {
    }

    record ThemeDef(int order, String title, List<TopicDef> topics) {
    }

    record TopicDef(String code, String title) {
    }

    record QuestionDef(String id, String passage, String text, String svg, List<String> options, Integer answer,
            String explanation, Integer difficulty) {
    }

    private final ThemeRepository themes;
    private final TopicRepository topics;
    private final QuestionRepository questions;
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
    private final JsonMapper json = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public CurriculumSeeder(ThemeRepository themes, TopicRepository topics, QuestionRepository questions) {
        this.themes = themes;
        this.topics = topics;
        this.questions = questions;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        for (Resource res : resolver.getResources("classpath*:curriculum/*/curriculum.json")) {
            String url = res.getURL().toString();
            String folder = url.substring(0, url.lastIndexOf("/curriculum.json"));
            folder = folder.substring(folder.lastIndexOf('/') + 1);
            seedCourse(folder, res);
        }
    }

    private void seedCourse(String folder, Resource curriculumRes) throws IOException {
        CurriculumFile file;
        try (InputStream in = curriculumRes.getInputStream()) {
            file = json.readValue(in, CurriculumFile.class);
        }
        Map<String, Topic> topicByCode = new java.util.HashMap<>();
        for (ThemeDef td : file.themes()) {
            Theme theme = themes.findByGradeAndSubjectAndSortOrder(file.grade(), file.subject(), td.order())
                    .orElseGet(() -> new Theme(file.grade(), file.subject(), td.order()));
            theme.setTitle(td.title());
            themes.save(theme);
            int i = 0;
            for (TopicDef tp : td.topics()) {
                Topic topic = topics.findByCode(tp.code()).orElseGet(() -> new Topic(tp.code()));
                topic.setTheme(theme);
                topic.setTitle(tp.title());
                topic.setSortOrder(td.order() * 100 + (++i));
                topics.save(topic);
                topicByCode.put(tp.code(), topic);
            }
        }

        int total = 0;
        int skipped = 0;
        Set<String> seen = new HashSet<>();
        Resource[] questionFiles = resolver.getResources("classpath*:curriculum/" + folder + "/questions/*.json");
        for (Resource qr : questionFiles) {
            String name = qr.getFilename();
            String code = name.substring(0, name.length() - ".json".length());
            Topic topic = topicByCode.get(code);
            if (topic == null) {
                log.warn("{}: müfredatta '{}' kodlu konu yok, dosya atlandı", folder, code);
                continue;
            }
            List<QuestionDef> defs;
            try (InputStream in = qr.getInputStream()) {
                defs = json.readValue(in, new TypeReference<List<QuestionDef>>() {
                });
            }
            Map<String, Question> existing = questions.findByTopic(topic).stream()
                    .collect(Collectors.toMap(Question::getExternalId, Function.identity()));
            for (QuestionDef d : defs) {
                if (!isValid(d) || !seen.add(d.id())) {
                    log.warn("{}: geçersiz/tekrarlı soru atlandı: {}", folder, d.id());
                    skipped++;
                    continue;
                }
                Question q = existing.containsKey(d.id()) ? existing.get(d.id())
                        : questions.findByExternalId(d.id()).orElseGet(() -> new Question(d.id()));
                q.setTopic(topic);
                q.setText(d.text().strip());
                q.setPassage(d.passage() == null || d.passage().isBlank() ? null : d.passage().strip());
                q.setSvg(d.svg() == null || d.svg().isBlank() ? null : d.svg());
                q.setOptions(d.options().stream().map(String::strip).toArray(String[]::new));
                q.setAnswer(d.answer());
                q.setExplanation(d.explanation());
                q.setDifficulty(d.difficulty() == null ? 1 : Math.clamp(d.difficulty(), 1, 3));
                q.setActive(true);
                questions.save(q);
                total++;
            }
            existing.values().stream()
                    .filter(q -> !seen.contains(q.getExternalId()))
                    .forEach(q -> q.setActive(false));
        }
        log.info("Müfredat yüklendi: {} ({}. sınıf {}) - {} konu, {} soru, {} atlandı",
                folder, file.grade(), file.subject(), topicByCode.size(), total, skipped);
    }

    private static boolean isValid(QuestionDef d) {
        return d.id() != null && d.text() != null && !d.text().isBlank()
                && d.options() != null && d.options().size() >= 2 && d.options().size() <= 6
                && d.options().stream().noneMatch(o -> o == null || o.isBlank())
                && d.answer() != null && d.answer() >= 0 && d.answer() < d.options().size()
                && (d.svg() == null || d.svg().strip().startsWith("<svg"));
    }
}
