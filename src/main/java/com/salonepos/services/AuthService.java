package com.salonepos.services;
import com.google.gson.JsonObject;
import com.salonepos.models.AppUser;
import com.salonepos.repositories.ProfileRepository;
import com.salonepos.security.SessionManager;

public final class AuthService {
    private final SupabaseClient client; private final ProfileRepository profiles; private final SessionManager session;
    public AuthService(SupabaseClient c, SessionManager s) { client=c; session=s; profiles=new ProfileRepository(c); }
    public AppUser login(String email, String password) {
        JsonObject auth=client.signIn(email,password).getAsJsonObject();
        String userId=auth.getAsJsonObject("user").get("id").getAsString();
        String access=auth.get("access_token").getAsString();
        String refresh=auth.has("refresh_token")?auth.get("refresh_token").getAsString():"";
        AppUser user=profiles.findCurrent(userId,email);
        session.start(user,access,refresh);
        return user;
    }
    public void logout() { try { client.signOut(); } finally { session.clear(); } }
}
