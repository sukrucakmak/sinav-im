package im.sinav.api.mail;

import java.nio.charset.StandardCharsets;

import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import im.sinav.api.config.AppProperties;

/** Spring Mail ile SMTP (Brevo) üzerinden gönderir. MAIL_HOST boşsa yalnızca loglar. */
@Component
public class SmtpMailGateway implements MailGateway {

    private static final Logger log = LoggerFactory.getLogger(SmtpMailGateway.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final AppProperties props;
    private final boolean enabled;

    public SmtpMailGateway(ObjectProvider<JavaMailSender> sender, AppProperties props,
            @Value("${spring.mail.host:}") String host) {
        this.sender = sender;
        this.props = props;
        this.enabled = host != null && !host.isBlank();
        if (!enabled) {
            log.info("MAIL_HOST ayarlı değil: mailler gönderilmeyecek, yalnızca loglanacak.");
        }
    }

    @Override
    public boolean send(MailMessage m) {
        if (!enabled) {
            log.info("Mail gönderilmedi (SMTP kapalı): {} -> {}", m.subject(), mask(m.to()));
            return true;
        }
        JavaMailSender mailSender = sender.getIfAvailable();
        if (mailSender == null) {
            log.error("JavaMailSender bulunamadı, mail gönderilemedi: {}", m.subject());
            return false;
        }
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            helper.setFrom(props.mail().from());
            helper.setTo(m.to());
            helper.setSubject(m.subject());
            helper.setText(m.text(), m.html());
            mailSender.send(mime);
            log.info("Mail gönderildi: {} -> {}", m.subject(), mask(m.to()));
            return true;
        } catch (Exception e) {
            log.error("Mail gönderilemedi: {} -> {}: {}", m.subject(), mask(m.to()), e.getMessage());
            return false;
        }
    }

    /** Loglarda adresin tamamı görünmesin: elif@example.com -> e***@example.com */
    static String mask(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
