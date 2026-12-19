-- E-posta doğrulama ve sınav sonuç maili (#27).

ALTER TABLE app_user
    ADD COLUMN email_verified_at TIMESTAMPTZ,
    ADD COLUMN result_emails     BOOLEAN NOT NULL DEFAULT TRUE;

-- Google ile giriş yapan hesapların adresi Google tarafından doğrulanmıştır.
UPDATE app_user SET email_verified_at = created_at WHERE google_sub IS NOT NULL;

CREATE TABLE email_verification (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    -- Bağlantıdaki token'ın SHA-256 özeti (hex); token'ın kendisi saklanmaz.
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ
);
CREATE INDEX ix_email_verification_user ON email_verification (user_id, created_at DESC);

-- Sonuç maili gönderildiğinde ya da gönderilmeyeceği kesinleştiğinde dolar.
ALTER TABLE exam ADD COLUMN result_mailed_at TIMESTAMPTZ;

-- Özellik devreye alınmadan önce biten (ya da süresi dolan) sınavlar için mail atılmaz.
UPDATE exam SET result_mailed_at = now() WHERE finished_at IS NOT NULL OR ends_at < now();

CREATE INDEX ix_exam_result_mail_pending ON exam (finished_at)
    WHERE finished_at IS NOT NULL AND result_mailed_at IS NULL;
