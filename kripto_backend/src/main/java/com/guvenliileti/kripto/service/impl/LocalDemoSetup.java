package com.guvenliileti.kripto.service.impl;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Properties;

public final class LocalDemoSetup {
    private record Account(String username, long phone, String firstName, String lastName, boolean admin) {}

    private static final List<Account> ACCOUNTS = List.of(
            new Account("demo.ayse", 905550000001L, "Ayşe", "Demo", false),
            new Account("demo.deniz", 905550000002L, "Deniz", "Demo", false),
            new Account("demo.yonetici", 905550000003L, "Yerel", "Yönetici", true));

    private LocalDemoSetup() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("A local credentials file path is required.");
        Path file = Path.of(args[0]).toAbsolutePath();
        try (Connection db = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:56432/guvenli_ileti",
                "guvenli_ileti", System.getenv("LOCAL_DB_PASSWORD"))) {
            if (!Files.exists(file)) {
                for (Account account : ACCOUNTS) {
                    if (exists(db, account.username())) {
                        throw new IllegalStateException("Demo password sheet is missing from an existing installation.");
                    }
                }
                writeFirstRunPasswords(file);
            }
            Properties passwords = new Properties();
            try (InputStream input = Files.newInputStream(file)) {
                passwords.load(input);
            }
            db.setAutoCommit(false);
            try {
                for (Account account : ACCOUNTS) {
                    String value = passwords.getProperty(account.username(), "");
                    if (!value.matches("[A-Za-z0-9_-]{32}")) {
                        throw new IllegalStateException("Malformed demo password sheet.");
                    }
                    if (exists(db, account.username())) continue;
                    char[] password = value.toCharArray();
                    try {
                        StandaloneAccountCommand.save(db, account.username(), account.phone(), account.admin(),
                                account.firstName(), account.lastName(), LocalPasswords.hash(password));
                    } finally {
                        Arrays.fill(password, '\0');
                    }
                }
                db.commit();
            } catch (Exception error) {
                db.rollback();
                throw error;
            }
        }
    }

    private static boolean exists(Connection db, String username) throws Exception {
        try (var query = db.prepareStatement("SELECT 1 FROM guvenli_ileti.local_accounts WHERE username = ?")) {
            query.setString(1, username);
            try (var result = query.executeQuery()) {
                return result.next();
            }
        }
    }

    private static void writeFirstRunPasswords(Path file) throws Exception {
        SecureRandom random = new SecureRandom();
        StringBuilder text = new StringBuilder("# Local classroom demo only — do not share this generated file.\n");
        byte[] bytes = new byte[24];
        Path temp = Files.createTempFile(file.getParent(), "demo-accounts-", ".tmp");
        try {
            for (Account account : ACCOUNTS) {
                random.nextBytes(bytes);
                text.append(account.username()).append('=')
                        .append(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)).append('\n');
            }
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
            Arrays.fill(bytes, (byte) 0);
        }
    }
}
