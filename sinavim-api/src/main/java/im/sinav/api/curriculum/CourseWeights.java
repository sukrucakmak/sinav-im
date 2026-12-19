package im.sinav.api.curriculum;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Karışık sınavda ders ağırlıkları: her dersin curriculum.json dosyasındaki "weight" alanı
 * (yoksa {@link #DEFAULT_WEIGHT}). Ağırlığı yüksek ders daha çok soru alır.
 */
@Component
public class CourseWeights {

    public static final int DEFAULT_WEIGHT = 2;

    private final Map<String, Integer> weights = new HashMap<>();

    public CourseWeights() {
        JsonMapper json = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        try {
            for (Resource r : new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:curriculum/*/curriculum.json")) {
                try (InputStream in = r.getInputStream()) {
                    JsonNode n = json.readTree(in);
                    JsonNode w = n.get("weight");
                    weights.put(key(n.get("grade").asInt(), n.get("subject").asString()),
                            w == null || w.isNull() ? DEFAULT_WEIGHT : Math.max(1, w.asInt()));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public int weight(int grade, String subject) {
        return weights.getOrDefault(key(grade, subject), DEFAULT_WEIGHT);
    }

    private static String key(int grade, String subject) {
        return grade + ":" + subject;
    }
}
