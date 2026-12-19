package im.sinav.api.mail;

import org.springframework.web.util.HtmlUtils;

/**
 * Maillerin ortak HTML iskeleti. Mail istemcileri CSS sınıflarını desteklemediği için stiller satır içidir;
 * tek sütunlu, en fazla 560 px genişlikte olduğundan telefonda da okunur.
 */
public final class MailLayout {

    private MailLayout() {
    }

    public static String esc(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }

    /**
     * @param heading     başlık (düz metin)
     * @param contentHtml gövde (hazır HTML; içine konan değişkenler {@link #esc} ile kaçırılmış olmalı)
     * @param buttonLabel düğme yazısı; null ise düğme yok
     * @param buttonUrl   düğme bağlantısı
     * @param footerHtml  alt bilgi (hazır HTML)
     */
    public static String html(String heading, String contentHtml, String buttonLabel, String buttonUrl,
            String footerHtml) {
        String button = buttonLabel == null ? "" : """
                <p style="margin:28px 0;text-align:center">
                  <a href="%s" style="display:inline-block;background:#4f46e5;color:#ffffff;text-decoration:none;\
                font-weight:700;padding:14px 28px;border-radius:10px;font-size:16px">%s</a>
                </p>
                <p style="margin:0 0 8px;color:#64748b;font-size:13px">Düğme çalışmazsa bu adresi tarayıcına yapıştır:<br>\
                <a href="%s" style="color:#4f46e5;word-break:break-all">%s</a></p>
                """.formatted(esc(buttonUrl), esc(buttonLabel), esc(buttonUrl), esc(buttonUrl));
        return """
                <!DOCTYPE html>
                <html lang="tr">
                <head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">\
                <title>%s</title></head>
                <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#0f172a">
                  <div style="max-width:560px;margin:0 auto;padding:24px 16px">
                    <p style="margin:0 0 16px;font-size:22px;font-weight:800;color:#4f46e5">sinav.im</p>
                    <div style="background:#ffffff;border-radius:14px;padding:28px 24px;line-height:1.55;font-size:15px">
                      <h1 style="margin:0 0 16px;font-size:20px">%s</h1>
                      %s
                      %s
                    </div>
                    <div style="padding:16px 4px;color:#64748b;font-size:12px;line-height:1.5">%s</div>
                  </div>
                </body>
                </html>
                """.formatted(esc(heading), esc(heading), contentHtml, button, footerHtml == null ? "" : footerHtml);
    }
}
