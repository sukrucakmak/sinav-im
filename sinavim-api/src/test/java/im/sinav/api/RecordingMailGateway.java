package im.sinav.api;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import im.sinav.api.mail.MailGateway;
import im.sinav.api.mail.MailMessage;

/** Testlerde SMTP yerine geçer: gönderilen mailleri bellekte tutar. */
public class RecordingMailGateway implements MailGateway {

    private final List<MailMessage> sent = new CopyOnWriteArrayList<>();
    private volatile boolean failing;

    @Override
    public boolean send(MailMessage message) {
        if (failing) {
            return false;
        }
        sent.add(message);
        return true;
    }

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    public List<MailMessage> to(String email) {
        return sent.stream().filter(m -> m.to().equalsIgnoreCase(email)).toList();
    }

    /** Mail arka planda gönderildiği için belirtilen sayıya ulaşana kadar en fazla 5 saniye bekler. */
    public List<MailMessage> await(String email, int count) throws InterruptedException {
        Instant until = Instant.now().plus(Duration.ofSeconds(5));
        while (to(email).size() < count && Instant.now().isBefore(until)) {
            Thread.sleep(50);
        }
        return to(email);
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {
        @Bean
        @Primary
        RecordingMailGateway recordingMailGateway() {
            return new RecordingMailGateway();
        }
    }
}
