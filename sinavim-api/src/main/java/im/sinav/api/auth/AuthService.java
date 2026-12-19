package im.sinav.api.auth;

import java.time.Instant;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import im.sinav.api.auth.AuthDtos.AuthResponse;
import im.sinav.api.auth.AuthDtos.LoginRequest;
import im.sinav.api.auth.AuthDtos.RegisterRequest;
import im.sinav.api.auth.AuthDtos.UserView;
import im.sinav.api.common.ApiException;
import im.sinav.api.config.AppProperties;
import im.sinav.api.user.User;
import im.sinav.api.user.UserRepository;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final GoogleTokenVerifier google;
    private final AppProperties props;
    private final EmailVerificationService verification;
    private final UnsubscribeLinks unsubscribeLinks;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens,
            GoogleTokenVerifier google, AppProperties props, EmailVerificationService verification,
            UnsubscribeLinks unsubscribeLinks) {
        this.props = props;
        this.verification = verification;
        this.unsubscribeLinks = unsubscribeLinks;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.google = google;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("Bu kullanıcı adı zaten alınmış.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Bu e-posta adresiyle kayıtlı bir hesap var.");
        }
        User user = new User(username, email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setDisplayName(username);
        users.save(user);
        verification.send(user);
        return respond(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = users.findByLogin(req.login().trim())
                .filter(u -> u.getPasswordHash() != null)
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Kullanıcı adı/e-posta veya şifre hatalı."));
        return respond(user);
    }

    @Transactional
    public AuthResponse loginWithGoogle(String credential) {
        GoogleTokenVerifier.GoogleUser g = google.verify(credential);
        if (g.email() == null || !g.emailVerified()) {
            throw ApiException.unauthorized("Google hesabınızın e-posta adresi doğrulanmamış.");
        }
        String email = g.email().toLowerCase(Locale.ROOT);
        User user = users.findByGoogleSub(g.sub())
                .or(() -> users.findByEmailIgnoreCase(email))
                .orElseGet(() -> {
                    User u = new User(uniqueUsername(email), email);
                    u.setDisplayName(g.name() != null ? g.name() : u.getUsername());
                    return u;
                });
        if (user.getGoogleSub() == null) {
            user.setGoogleSub(g.sub());
        }
        // Google adresin sahibini doğruladı (email_verified). Hesap başka bir adrese bağlıysa dokunma.
        if (email.equalsIgnoreCase(user.getEmail())) {
            user.markEmailVerified(Instant.now());
        }
        users.save(user);
        return respond(user);
    }

    @Transactional(readOnly = true)
    public UserView me(Long userId) {
        return users.findById(userId).map(UserView::of)
                .orElseThrow(() -> ApiException.unauthorized("Kullanıcı bulunamadı."));
    }

    @Transactional
    public UserView updatePreferences(Long userId, boolean resultEmails) {
        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Kullanıcı bulunamadı."));
        user.setResultEmails(resultEmails);
        users.save(user);
        return UserView.of(user);
    }

    /** Sonuç mailindeki imzalı bağlantıyla, oturum açmadan sonuç maillerini kapatır. */
    @Transactional
    public void unsubscribe(Long userId, String signature) {
        if (!unsubscribeLinks.valid(userId, signature)) {
            throw ApiException.badRequest("Bağlantı geçersiz. Giriş yapıp Hesabım sayfasından da kapatabilirsin.");
        }
        users.findById(userId).ifPresent(u -> {
            u.setResultEmails(false);
            users.save(u);
        });
    }

    private AuthResponse respond(User user) {
        user.setLastLoginAt(Instant.now());
        if (!user.isAdmin() && props.admin().matches(user.getUsername(), user.getEmail())) {
            user.setRole(User.ROLE_ADMIN);
        }
        users.save(user);
        return new AuthResponse(tokens.issue(user), UserView.of(user));
    }

    private String uniqueUsername(String email) {
        String base = email.substring(0, email.indexOf('@')).replaceAll("[^a-zA-Z0-9_.]", "");
        if (base.length() < 3) {
            base = (base + "ogrenci").substring(0, Math.max(3, base.length()));
        }
        if (base.length() > 24) {
            base = base.substring(0, 24);
        }
        String candidate = base;
        int i = 1;
        while (users.existsByUsernameIgnoreCase(candidate)) {
            candidate = base + (++i);
        }
        return candidate;
    }
}
