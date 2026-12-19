package im.sinav.api.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import im.sinav.api.config.AppProperties;

/**
 * Sonuç maillerindeki "bu mailleri kapat" bağlantısı. Bağlantı oturum gerektirmez; kullanıcı numarası,
 * sunucunun gizli anahtarıyla (JWT_SECRET) imzalanır, böylece başkasının tercihi değiştirilemez.
 */
@Component
public class UnsubscribeLinks {

    private final SecretKey key;
    private final AppProperties props;

    public UnsubscribeLinks(SecretKey jwtSecretKey, AppProperties props) {
        this.key = jwtSecretKey;
        this.props = props;
    }

    public String link(Long userId) {
        return props.mail().link("/abonelik-iptal?u=" + userId + "&s=" + sign(userId));
    }

    public boolean valid(Long userId, String signature) {
        if (userId == null || signature == null) {
            return false;
        }
        return MessageDigest.isEqual(sign(userId).getBytes(StandardCharsets.US_ASCII),
                signature.trim().getBytes(StandardCharsets.US_ASCII));
    }

    String sign(Long userId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            byte[] out = mac.doFinal(("result-emails-off:" + userId).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
