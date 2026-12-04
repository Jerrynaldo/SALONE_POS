package com.salonepos.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Properties;

public record AppConfig(String supabaseUrl, String anonKey, int timeoutSeconds,
                        int sessionTimeoutMinutes, String currency) {
    public static AppConfig load() {
        Properties p = new Properties();
        Path local = Path.of(".env");
        if (Files.exists(local)) {
            try {
                for (String line : Files.readAllLines(local)) {
                    String s = line.trim();
                    if (s.isEmpty() || s.startsWith("#") || !s.contains("=")) continue;
                    int i = s.indexOf('=');
                    System.setProperty(s.substring(0, i).trim(), s.substring(i + 1).trim());
                }
            } catch (IOException e) { throw new IllegalStateException("Cannot read local .env", e); }
        }
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) { throw new IllegalStateException("Cannot load application properties", e); }
        String url = env("SUPABASE_URL");
        String key = env("SUPABASE_ANON_KEY");
        return new AppConfig(url, key, Integer.parseInt(p.getProperty("app.request.timeout.seconds", "20")),
                Integer.parseInt(p.getProperty("app.session.timeout.minutes", "30")),
                p.getProperty("app.currency", "NLE"));
    }
    private static String env(String key) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) v = System.getProperty(key);
        return v == null ? "" : v.trim();
    }
    public boolean isConfigured() { return !supabaseUrl.isBlank() && !anonKey.isBlank(); }
}
