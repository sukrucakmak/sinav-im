package im.sinav.api.mail;

/** Mail gönderimi. Testler bu arayüzün yerine gönderilenleri kaydeden bir sürüm koyar. */
public interface MailGateway {

    /**
     * Maili gönderir. Hata fırlatmaz: gönderilemezse loglar ve false döner.
     * SMTP ayarlanmamışsa maili göndermeden loglar ve true döner.
     */
    boolean send(MailMessage message);
}
