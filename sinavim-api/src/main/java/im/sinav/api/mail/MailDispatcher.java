package im.sinav.api.mail;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * {@link MailRequested} olaylarını işlem kaydedildikten sonra arka planda gönderir;
 * böylece SMTP yavaşlığı ya da hatası kullanıcının isteğini bekletmez veya bozmaz.
 */
@Component
public class MailDispatcher {

    private final MailGateway gateway;

    public MailDispatcher(MailGateway gateway) {
        this.gateway = gateway;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(MailRequested event) {
        gateway.send(event.message());
    }
}
