package com.guvenliileti.kripto_frontend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.Locale;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class BackendClient {
    // Release builds use the backend address compiled into this client.
    static final Long VERSIYON = 4L;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
    private final String base = configuredBase();
    private String token;

    JsonNode request(String method, String path, JsonNode body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(45)).header("Accept", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json; charset=UTF-8");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body), StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new BackendException(response.statusCode(), response.body());
        }
        String value = response.body();
        return value == null || value.isBlank() ? json.nullNode() : json.readTree(value);
    }

    private static String configuredBase() {
        String configured = System.getProperty("kripto.backend.url", System.getenv("KRIPTO_BACKEND_URL"));
        URI uri = URI.create(configured == null || configured.isBlank()
                ? "http://127.0.0.1:16060" : configured.trim());
        String host = uri.getHost();
        boolean loopback = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "[::1]".equals(host);
        if (host == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || (uri.getPath() != null && !uri.getPath().matches("/*"))
                || !("https".equalsIgnoreCase(uri.getScheme())
                || (loopback && "http".equalsIgnoreCase(uri.getScheme())))) {
            throw new IllegalArgumentException("Sunucu adresi HTTPS kullanmalı ve yalnızca sunucu adresini içermelidir.");
        }
        return uri.toString().replaceAll("/+$", "");
    }

    long getLatestVersion() throws Exception {
        JsonNode response = request("GET", "/kripto/versiyon", null);
        if (response == null || !response.canConvertToLong() || response.longValue() < 1) {
            throw new IllegalStateException("Sunucudan geçerli bir uygulama versiyonu alınamadı.");
        }
        return response.longValue();
    }

    void downloadUpdate(Path destination) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/kripto/versiyon/download"))
                .timeout(Duration.ofMinutes(30))
                .header("Accept", "application/zip")
                .GET()
                .build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        Path partial = null;
        try (InputStream input = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                throw new BackendException(response.statusCode(), message);
            }
            String contentType = response.headers().firstValue("Content-Type").orElse("");
            if (!contentType.toLowerCase(Locale.ROOT).startsWith("application/zip")) {
                throw new IllegalStateException("Sunucu beklenen ZIP dosyasını döndürmedi.");
            }
            Path absoluteDestination = destination.toAbsolutePath();
            partial = Files.createTempFile(absoluteDestination.getParent(), ".guvenli-ileti-", ".part");
            try (OutputStream output = Files.newOutputStream(partial, StandardOpenOption.WRITE)) {
                input.transferTo(output);
            }
            validateUpdateArchive(partial);
            try {
                Files.move(partial, absoluteDestination, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(partial, absoluteDestination, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            if (partial != null) Files.deleteIfExists(partial);
            throw e;
        }
    }

    private void validateUpdateArchive(Path archive) throws Exception {
        boolean containsApplicationFolder = false;
        try (ZipFile zip = new ZipFile(archive.toFile(), StandardCharsets.UTF_8)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            byte[] buffer = new byte[8192];
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().equals("GuvenliIleti/") || entry.getName().startsWith("GuvenliIleti/")) {
                    containsApplicationFolder = true;
                }
                try (InputStream entryStream = zip.getInputStream(entry)) {
                    while (entryStream.read(buffer) != -1) {
                    // Read entries fully to verify their CRC before reporting a successful download.
                    }
                }
            }
        }
        if (!containsApplicationFolder) {
            throw new IllegalStateException("İndirilen arşivde GuvenliIleti klasörü bulunamadı.");
        }
    }

    JsonNode requestText(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(45))
                .header("Accept", "application/json").header("Content-Type", "text/plain; charset=UTF-8");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        HttpResponse<String> response = http.send(builder.method(method,
                        body == null ? HttpRequest.BodyPublishers.noBody()
                                : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new BackendException(response.statusCode(), response.body());
        }
        String value = response.body();
        return value == null || value.isBlank() ? json.nullNode() : json.readTree(value);
    }

    ObjectNode object() { return json.createObjectNode(); }
    void setToken(String value) { token = value; }
    String token() { return token; }
    ObjectMapper mapper() { return json; }
    String baseUrl() { return base; }

    static final class BackendException extends Exception {
        final int status;
        BackendException(int status, String message) { super(message); this.status = status; }
    }
}
