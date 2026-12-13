package im.sinav.api.auth;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import im.sinav.api.common.ApiException;
import im.sinav.api.config.AppProperties;
import im.sinav.api.user.User;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final AppProperties props;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("sinav.im")
                .issuedAt(now)
                .expiresAt(now.plus(props.jwt().ttl()))
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public static Long userId(Jwt jwt) {
        if (jwt == null) {
            throw ApiException.unauthorized("Oturum açmanız gerekiyor.");
        }
        return Long.valueOf(jwt.getSubject());
    }
}
