INSERT INTO guvenli_ileti.sevk_birimleri_birim (id, birim)
VALUES (1, 'Kullanıcılar') ON CONFLICT (id) DO NOTHING;

CREATE SEQUENCE IF NOT EXISTS guvenli_ileti.local_directory_id START 1000000;

CREATE TABLE IF NOT EXISTS guvenli_ileti.local_accounts (
    username VARCHAR(64) PRIMARY KEY REFERENCES guvenli_ileti.sevk_birimleri(isim) ON DELETE CASCADE,
    password_hash TEXT NOT NULL,
    login_version UUID NOT NULL DEFAULT gen_random_uuid(),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS guvenli_ileti.local_sessions (
    token_hash CHAR(64) PRIMARY KEY,
    username VARCHAR(64) NOT NULL REFERENCES guvenli_ileti.local_accounts(username) ON DELETE CASCADE,
    login_version UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS local_sessions_expiry_idx ON guvenli_ileti.local_sessions (expires_at);
CREATE INDEX IF NOT EXISTS local_sessions_user_idx ON guvenli_ileti.local_sessions (username);
