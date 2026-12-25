package com.guvenliileti.kripto.service.impl;

import java.io.Console;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Objects;

public final class StandaloneAccountCommand {
    private StandaloneAccountCommand() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 5 || !args[0].matches("[a-z][a-z0-9._-]{2,63}")
                || !args[1].matches("\\+[1-9][0-9]{7,14}")
                || !args[2].matches("USER|ADMIN")
                || args[3].isBlank() || args[3].length() > 80 || args[4].isBlank() || args[4].length() > 80) {
            throw new IllegalArgumentException("Usage: <username> <+phone> <USER|ADMIN> <first-name> <last-name>");
        }
        Console console = Objects.requireNonNull(System.console(), "An interactive terminal is required.");
        char[] password = console.readPassword("Parola (en az 14 karakter): ");
        char[] confirm = console.readPassword("Parolayı tekrar girin: ");
        try {
            if (password == null || password.length < 14 || password.length > 256 || !Arrays.equals(password, confirm)) {
                throw new IllegalArgumentException("Parolalar eşleşmeli ve 14–256 karakter uzunluğunda olmalıdır.");
            }
            try (Connection db = DriverManager.getConnection(env("KRIPTO_DB_URL"), env("KRIPTO_DB_USERNAME"),
                    env("KRIPTO_DB_PASSWORD"))) {
                db.setAutoCommit(false);
                try {
                    save(db, args[0], Long.parseLong(args[1].substring(1)), "ADMIN".equals(args[2]),
                            args[3], args[4], LocalPasswords.hash(password));
                    db.commit();
                } catch (Exception e) {
                    db.rollback();
                    throw e;
                }
            }
            console.printf("Hesap kaydedildi: %s%n", args[0]);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirm != null) Arrays.fill(confirm, '\0');
        }
    }

    static void save(Connection db, String username, long phone, boolean admin, String firstName,
                     String lastName, String passwordHash) throws Exception {
        try (var directory = db.prepareStatement("""
                INSERT INTO guvenli_ileti.sevk_birimleri (isim, telefon, unvan, birim, id, ad, soyad, birimid, admin)
                VALUES (?, ?, 'Üye', 'Kullanıcılar', nextval('guvenli_ileti.local_directory_id'), ?, ?, 1, ?)
                ON CONFLICT (isim) DO UPDATE SET telefon = EXCLUDED.telefon, ad = EXCLUDED.ad,
                soyad = EXCLUDED.soyad, admin = EXCLUDED.admin
                """);
             var accounts = db.prepareStatement("""
                INSERT INTO guvenli_ileti.local_accounts (username, password_hash) VALUES (?, ?)
                ON CONFLICT (username) DO UPDATE SET password_hash = EXCLUDED.password_hash,
                login_version = gen_random_uuid(), active = TRUE
                """);
             var sessions = db.prepareStatement("DELETE FROM guvenli_ileti.local_sessions WHERE username = ?")) {
            directory.setString(1, username);
            directory.setLong(2, phone);
            directory.setString(3, firstName);
            directory.setString(4, lastName);
            directory.setInt(5, admin ? 1 : 0);
            directory.executeUpdate();
            accounts.setString(1, username);
            accounts.setString(2, passwordHash);
            accounts.executeUpdate();
            sessions.setString(1, username);
            sessions.executeUpdate();
        }
    }

    private static String env(String name) {
        return Objects.requireNonNull(System.getenv(name), name + " must be configured.");
    }
}
