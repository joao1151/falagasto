package br.com.falagasto.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Hosting providers hand out "postgresql://user:password@host/database", which JDBC does not accept.
 * Translating it means one value to paste when deploying, instead of three.
 */
public final class DatabaseUrl {

    private DatabaseUrl() {}

    /** Returns the DB_* values read by application.yml, or nothing when there is no URL. */
    public static Map<String, Object> toProperties(String databaseUrl) {
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return Map.of();
        }
        URI uri;
        try {
            uri = URI.create(databaseUrl.strip());
        } catch (IllegalArgumentException e) {
            throw invalid(); // without the cause: its message would print the password in the logs
        }
        String[] user = uri.getRawUserInfo() == null ? new String[0] : uri.getRawUserInfo().split(":", 2);
        if (!"postgresql".equals(uri.getScheme()) && !"postgres".equals(uri.getScheme())
                || uri.getHost() == null || user.length != 2) {
            throw invalid();
        }
        String port = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        boolean local = uri.getHost().equals("localhost") || uri.getHost().equals("127.0.0.1");
        return Map.of(
                "DB_URL", "jdbc:postgresql://" + uri.getHost() + port + uri.getPath() + (local ? "" : "?sslmode=require"),
                "DB_USER", decode(user[0]),
                "DB_PASSWORD", decode(user[1]));
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("DATABASE_URL must look like postgresql://user:password@host/database");
    }
}
