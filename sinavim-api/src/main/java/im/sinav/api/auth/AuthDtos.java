package im.sinav.api.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import im.sinav.api.user.User;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Kullanıcı adı zorunludur.")
            @Pattern(regexp = "^[a-zA-Z0-9_.]{3,30}$",
                    message = "Kullanıcı adı 3-30 karakter olmalı; harf, rakam, nokta ve alt çizgi içerebilir.")
            String username,
            @NotBlank(message = "E-posta zorunludur.")
            @Email(message = "Geçerli bir e-posta adresi girin.")
            @Size(max = 255)
            String email,
            @NotBlank(message = "Şifre zorunludur.")
            @Size(min = 6, max = 100, message = "Şifre en az 6 karakter olmalı.")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Kullanıcı adı veya e-posta zorunludur.") String login,
            @NotBlank(message = "Şifre zorunludur.") String password) {
    }

    public record GoogleLoginRequest(@NotBlank String credential) {
    }

    public record UserView(Long id, String username, String email, String displayName, String role,
            boolean emailVerified, boolean resultEmails) {
        public static UserView of(User u) {
            return new UserView(u.getId(), u.getUsername(), u.getEmail(), u.getDisplayName(), u.getRole(),
                    u.isEmailVerified(), u.isResultEmails());
        }
    }

    public record VerifyEmailRequest(@NotBlank(message = "Doğrulama bağlantısı eksik.") String token) {
    }

    public record VerifyEmailResponse(String email) {
    }

    public record PreferencesRequest(@NotNull Boolean resultEmails) {
    }

    public record UnsubscribeRequest(@NotNull Long u, @NotBlank String s) {
    }

    public record AuthResponse(String token, UserView user) {
    }

    public record AuthConfig(boolean googleEnabled, String googleClientId) {
    }
}
