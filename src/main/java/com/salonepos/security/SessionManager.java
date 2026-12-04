package com.salonepos.security;

import com.salonepos.models.AppUser;
import java.time.Instant;
import java.util.Optional;

public final class SessionManager {
    private AppUser user;
    private String accessToken;
    private String refreshToken;
    private Instant lastActivity;
    public synchronized void start(AppUser user, String accessToken, String refreshToken) {
        this.user = user; this.accessToken = accessToken; this.refreshToken = refreshToken;
        this.lastActivity = Instant.now();
    }
    public synchronized Optional<AppUser> user() { touch(); return Optional.ofNullable(user); }
    public synchronized String accessToken() { touch(); return accessToken; }
    public synchronized String refreshToken() { return refreshToken; }
    public synchronized boolean isAuthenticated() { return user != null && accessToken != null; }
    public synchronized void touch() { if (user != null) lastActivity = Instant.now(); }
    public synchronized boolean expired(int minutes) {
        return user != null && lastActivity != null && lastActivity.plusSeconds(minutes * 60L).isBefore(Instant.now());
    }
    public synchronized void clear() { user = null; accessToken = null; refreshToken = null; lastActivity = null; }
}
