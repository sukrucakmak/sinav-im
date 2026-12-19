package im.sinav.api.mail;

/** Bir işlem (transaction) başarıyla kaydedildikten sonra arka planda gönderilecek mail. */
public record MailRequested(MailMessage message) {
}
