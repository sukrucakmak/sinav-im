package im.sinav.api.auth;

import java.util.List;
import java.util.Set;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import im.sinav.api.common.ApiException;
import im.sinav.api.config.AppProperties;

/**
 * Google Identity Services'ın tarayıcıda ürettiği ID token'ı (credential) doğrular.
 * İmza Google'ın JWK seti ile, issuer ve audience (bizim client id) kontrol edilir.
 */
@Component
public class GoogleTokenVerifier {

    private static final String JWKS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final AppProperties props;
    private volatile NimbusJwtDecoder decoder;

    public GoogleTokenVerifier(AppProperties props) {
        this.props = props;
    }

    public record GoogleUser(String sub, String email, boolean emailVerified, String name) {
    }

    public GoogleUser verify(String idToken) {
        if (!props.google().enabled()) {
            throw ApiException.badRequest("Google ile giriş bu sunucuda etkin değil.");
        }
        try {
            Jwt jwt = decoder().decode(idToken);
            Boolean verified = jwt.getClaim("email_verified");
            return new GoogleUser(jwt.getSubject(), jwt.getClaimAsString("email"),
                    Boolean.TRUE.equals(verified), jwt.getClaimAsString("name"));
        } catch (JwtException e) {
            throw ApiException.unauthorized("Google oturumu doğrulanamadı.");
        }
    }

    private NimbusJwtDecoder decoder() {
        NimbusJwtDecoder d = decoder;
        if (d == null) {
            synchronized (this) {
                if (decoder == null) {
                    d = NimbusJwtDecoder.withJwkSetUri(JWKS_URI).build();
                    String clientId = props.google().clientId();
                    OAuth2TokenValidator<Jwt> issuer = jwt -> ISSUERS.contains(jwt.getClaimAsString("iss"))
                            ? OAuth2TokenValidatorResult.success()
                            : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "issuer", null));
                    OAuth2TokenValidator<Jwt> audience = jwt -> {
                        List<String> aud = jwt.getAudience();
                        return aud != null && aud.contains(clientId)
                                ? OAuth2TokenValidatorResult.success()
                                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "audience", null));
                    };
                    d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), issuer, audience));
                    decoder = d;
                }
                d = decoder;
            }
        }
        return d;
    }
}
