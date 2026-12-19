package im.sinav.api.mail;

/** Gönderilecek tek bir mail: HTML gövde ve düz metin yedeği. */
public record MailMessage(String to, String subject, String html, String text) {
}
