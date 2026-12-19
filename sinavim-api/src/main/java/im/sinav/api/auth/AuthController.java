package im.sinav.api.auth;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import im.sinav.api.auth.AuthDtos.AuthConfig;
import im.sinav.api.auth.AuthDtos.AuthResponse;
import im.sinav.api.auth.AuthDtos.GoogleLoginRequest;
import im.sinav.api.auth.AuthDtos.LoginRequest;
import im.sinav.api.auth.AuthDtos.PreferencesRequest;
import im.sinav.api.auth.AuthDtos.RegisterRequest;
import im.sinav.api.auth.AuthDtos.UnsubscribeRequest;
import im.sinav.api.auth.AuthDtos.UserView;
import im.sinav.api.auth.AuthDtos.VerifyEmailRequest;
import im.sinav.api.auth.AuthDtos.VerifyEmailResponse;
import im.sinav.api.config.AppProperties;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final EmailVerificationService verification;
    private final AppProperties props;

    public AuthController(AuthService auth, EmailVerificationService verification, AppProperties props) {
        this.auth = auth;
        this.verification = verification;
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

    @PutMapping("/me/preferences")
    public UserView preferences(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesRequest req) {
        return auth.updatePreferences(TokenService.userId(jwt), req.resultEmails());
    }

    @PostMapping("/verify-email")
    public VerifyEmailResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest req) {
        return new VerifyEmailResponse(verification.verify(req.token()).getEmail());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendVerification(@AuthenticationPrincipal Jwt jwt) {
        verification.resend(TokenService.userId(jwt));
    }

    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@Valid @RequestBody UnsubscribeRequest req) {
        auth.unsubscribe(req.u(), req.s());
    }
}
