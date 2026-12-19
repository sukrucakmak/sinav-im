package im.sinav.api.config;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sinavim")
public record AppProperties(Jwt jwt, Google google, Exam exam, Mail mail, Admin admin) {

    public AppProperties {
        if (admin == null) {
            admin = new Admin(List.of());
        }
        if (mail == null) {
            mail = new Mail(null, null);
        }
    }

    /** Gönderen adres ve maillerdeki bağlantıların kök adresi (APP_BASE_URL). */
    public record Mail(String from, String baseUrl) {
        public Mail {
            from = from == null || from.isBlank() ? "sinav.im <bildirim@sinav.im>" : from.trim();
            baseUrl = baseUrl == null || baseUrl.isBlank() ? "http://localhost:3000"
                    : baseUrl.trim().replaceAll("/+$", "");
        }

        public String link(String path) {
            return baseUrl + path;
        }
    }

    public record Jwt(String secret, Duration ttl) {
    }

    public record Google(String clientId) {
        public boolean enabled() {
            return clientId != null && !clientId.isBlank();
        }
    }

    public record Exam(int secondsPerQuestion) {
    }

    /** Kullanıcı adı ya da e-postası bu listede olan hesaplar yönetici yapılır (ADMIN_USERS). */
    public record Admin(List<String> users) {
        public Admin {
            users = users == null ? List.of()
                    : users.stream().map(String::trim).filter(s -> !s.isEmpty())
                            .map(s -> s.toLowerCase(Locale.ROOT)).toList();
        }

        public boolean matches(String username, String email) {
            return users.contains(username.toLowerCase(Locale.ROOT)) || users.contains(email.toLowerCase(Locale.ROOT));
        }
    }
}
