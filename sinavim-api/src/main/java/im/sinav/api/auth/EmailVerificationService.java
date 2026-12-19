package im.sinav.api.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import im.sinav.api.common.ApiException;
import im.sinav.api.config.AppProperties;
import im.sinav.api.mail.MailLayout;
import im.sinav.api.mail.MailMessage;
import im.sinav.api.mail.MailRequested;
import im.sinav.api.user.User;
import im.sinav.api.user.UserRepository;

/**
 * E-posta doğrulama bağlantıları: tek kullanımlık, 24 saat geçerli. Veritabanında yalnızca token'ın
 * SHA-256 özeti tutulur; bağlantı sızmadıkça veritabanı okunsa bile token elde edilemez.
 */
@Service
public class EmailVerificationService {

    static final Duration TTL = Duration.ofHours(24);
    /** Aynı kullanıcıya iki bağlantı arasında beklenecek en kısa süre. */
    static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    /** Bir kullanıcıya 24 saatte gönderilebilecek en fazla bağlantı. */
    static final int DAILY_LIMIT = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcClient jdbc;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final AppProperties props;
    private final Clock clock = Clock.systemUTC();

    public EmailVerificationService(JdbcClient jdbc, UserRepository users, ApplicationEventPublisher events,
            AppProperties props) {
        this.jdbc = jdbc;
        this.users = users;
        this.events = events;
        this.props = props;
    }

    /** Yeni bir doğrulama bağlantısı oluşturur; mail, işlem kaydedildikten sonra arka planda gider. */
    @Transactional
    public void send(User user) {
        Instant now = Instant.now(clock);
        String token = newToken();
        jdbc.sql("""
                INSERT INTO email_verification (user_id, token_hash, created_at, expires_at)
                VALUES (:user, :hash, :now, :expires)
                """)
                .param("user", user.getId())
                .param("hash", sha256(token))
                .param("now", Timestamp.from(now))
                .param("expires", Timestamp.from(now.plus(TTL)))
                .update();
        events.publishEvent(new MailRequested(mail(user, props.mail().link("/dogrula?token=" + token))));
    }

    /** Oturumu açık kullanıcının isteğiyle bağlantıyı yeniden gönderir (sıklık sınırlı). */
    @Transactional
    public void resend(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Kullanıcı bulunamadı."));
        if (user.isEmailVerified()) {
            throw ApiException.conflict("E-posta adresin zaten doğrulanmış.");
        }
        Instant now = Instant.now(clock);
        Optional<Timestamp> last = jdbc.sql("""
                SELECT created_at FROM email_verification WHERE user_id = :user ORDER BY created_at DESC LIMIT 1
                """).param("user", userId).query(Timestamp.class).optional();
        if (last.isPresent() && last.get().toInstant().plus(RESEND_COOLDOWN).isAfter(now)) {
            throw ApiException.tooManyRequests("Bağlantı az önce gönderildi. Lütfen bir dakika sonra tekrar dene.");
        }
        long today = jdbc.sql("""
                SELECT count(*) FROM email_verification WHERE user_id = :user AND created_at > :since
                """).param("user", userId).param("since", Timestamp.from(now.minus(Duration.ofHours(24))))
                .query(Long.class).single();
        if (today >= DAILY_LIMIT) {
            throw ApiException.tooManyRequests("Bugün çok fazla doğrulama bağlantısı istendi. Lütfen yarın tekrar dene.");
        }
        send(user);
    }

    /** Bağlantıdaki token'ı doğrular ve hesabın adresini doğrulanmış sayar. */
    @Transactional
    public User verify(String token) {
        Instant now = Instant.now(clock);
        record Row(Long id, Long userId, Timestamp expiresAt, Timestamp usedAt) {
        }
        Row row = jdbc.sql("""
                SELECT id, user_id, expires_at, used_at FROM email_verification WHERE token_hash = :hash FOR UPDATE
                """).param("hash", sha256(token == null ? "" : token.trim()))
                .query(Row.class).optional()
                .orElseThrow(() -> invalid());
        if (row.usedAt() != null || row.expiresAt().toInstant().isBefore(now)) {
            throw invalid();
        }
        jdbc.sql("UPDATE email_verification SET used_at = :now WHERE id = :id")
                .param("now", Timestamp.from(now)).param("id", row.id()).update();
        User user = users.findById(row.userId()).orElseThrow(() -> invalid());
        user.markEmailVerified(now);
        users.save(user);
        return user;
    }

    private static ApiException invalid() {
        return ApiException.badRequest("Doğrulama bağlantısı geçersiz ya da süresi dolmuş. "
                + "Giriş yapıp yeni bir bağlantı isteyebilirsin.");
    }

    private static MailMessage mail(User user, String link) {
        String name = user.getDisplayName() != null ? user.getDisplayName() : user.getUsername();
        String html = MailLayout.html("E-posta adresini doğrula",
                """
                <p style="margin:0 0 12px">Merhaba %s,</p>
                <p style="margin:0">sinav.im hesabını açtığın için teşekkürler. Bu adresin sana ait olduğunu \
                doğrulamak için aşağıdaki düğmeye tıkla. Doğruladıktan sonra sınav sonuçların da bu adrese gelecek.</p>
                """.formatted(MailLayout.esc(name)),
                "E-postamı doğrula", link,
                "Bağlantı 24 saat geçerlidir. Bu hesabı sen açmadıysan bu maili dikkate alma.");
        String text = """
                Merhaba %s,

                sinav.im hesabını açtığın için teşekkürler. E-posta adresini doğrulamak için bu bağlantıyı aç:
                %s

                Bağlantı 24 saat geçerlidir. Bu hesabı sen açmadıysan bu maili dikkate alma.
                """.formatted(name, link);
        return new MailMessage(user.getEmail(), "sinav.im: e-posta adresini doğrula", html, text);
    }

    static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
