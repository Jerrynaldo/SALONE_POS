package com.salonepos.repositories;
import com.google.gson.*;
import com.salonepos.models.*;
import com.salonepos.services.SupabaseClient;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class ProfileRepository {
    private final SupabaseClient client;
    public ProfileRepository(SupabaseClient client) { this.client = client; }
    public AppUser findCurrent(String userId, String email) {
        String q = "select=id,email,full_name,role,is_active&id=eq." + enc(userId) + "&limit=1";
        JsonElement data = client.get("profiles", q);
        if (!data.isJsonArray() || data.getAsJsonArray().isEmpty()) throw new IllegalStateException("Your user profile has not been provisioned. Contact an administrator.");
        JsonObject o = data.getAsJsonArray().get(0).getAsJsonObject();
        boolean active = o.has("is_active") && o.get("is_active").getAsBoolean();
        if (!active) throw new SecurityException("This account is disabled.");
        return new AppUser(str(o,"id"), email, str(o,"full_name"), UserRole.from(str(o,"role")), active);
    }
    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }
    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
