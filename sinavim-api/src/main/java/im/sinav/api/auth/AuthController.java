package im.sinav.api.auth;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import im.sinav.api.auth.AuthDtos.AuthConfig;
import im.sinav.api.auth.AuthDtos.AuthResponse;
import im.sinav.api.auth.AuthDtos.GoogleLoginRequest;
import im.sinav.api.auth.AuthDtos.LoginRequest;
import im.sinav.api.auth.AuthDtos.RegisterRequest;
import im.sinav.api.auth.AuthDtos.UserView;
import im.sinav.api.config.AppProperties;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final AppProperties props;

    public AuthController(AuthService auth, AppProperties props) {
        this.auth = auth;
        this.props = props;
    }

    @GetMapping("/config")
    public AuthConfig config() {
        return new AuthConfig(props.google().enabled(), props.google().enabled() ? props.google().clientId() : null);
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest req) {
        return auth.loginWithGoogle(req.credential());
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        return auth.me(TokenService.userId(jwt));
    }
}
