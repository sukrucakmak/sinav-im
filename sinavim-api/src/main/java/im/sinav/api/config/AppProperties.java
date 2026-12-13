package im.sinav.api.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sinavim")
public record AppProperties(Jwt jwt, Google google, Exam exam) {

    public record Jwt(String secret, Duration ttl) {
    }

    public record Google(String clientId) {
        public boolean enabled() {
            return clientId != null && !clientId.isBlank();
        }
    }

    public record Exam(int secondsPerQuestion) {
    }
}
