package com.salonepos.services;

import com.google.gson.*;
import com.salonepos.config.AppConfig;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public final class SupabaseClient {
    private final AppConfig config;
    private final HttpClient http;
    private final Gson gson = new Gson();
    private String accessToken;
    public SupabaseClient(AppConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(config.timeoutSeconds())).build();
    }
    public boolean isConfigured() { return config.isConfigured(); }
    public synchronized void setAccessToken(String token) { accessToken = token; }
    public synchronized void clearToken() { accessToken = null; }
    public JsonElement get(String table, String query) { return request("GET", "/rest/v1/" + table + (query == null ? "" : "?" + query), null, false); }
    public JsonElement post(String path, JsonElement body, boolean preferRepresentation) {
        return request("POST", path, body, preferRepresentation);
    }
    public JsonElement patch(String path, JsonElement body) { return request("PATCH", path, body, true); }
    public JsonElement delete(String path) { return request("DELETE", path, null, false); }
    public JsonElement rpc(String function, JsonElement body) { return request("POST", "/rest/v1/rpc/" + function, body, false); }
    /** Calls a deployed Supabase Edge Function using the current signed-in user's access token. */
    public JsonElement invokeFunction(String function, JsonElement body) {
        if (function == null || !function.matches("[a-z0-9-]+"))
            throw new IllegalArgumentException("Invalid Edge Function name.");
        return request("POST", "/functions/v1/" + function, body, false);
    }
    public JsonElement signIn(String email, String password) {
        JsonObject body = new JsonObject(); body.addProperty("email", email); body.addProperty("password", password);
        JsonElement result = request("POST", "/auth/v1/token?grant_type=password", body, false);
        if (result != null && result.isJsonObject() && result.getAsJsonObject().has("access_token"))
            setAccessToken(result.getAsJsonObject().get("access_token").getAsString());
        return result;
    }
    public void signOut() { try { request("POST", "/auth/v1/logout", new JsonObject(), false); } finally { clearToken(); } }
    private JsonElement request(String method, String path, JsonElement body, boolean representation) {
        if (!config.isConfigured()) throw new ApiException("Supabase is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY.", -1);
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(config.supabaseUrl() + path))
                .timeout(Duration.ofSeconds(config.timeoutSeconds()))
                .header("apikey", config.anonKey()).header("Accept", "application/json");
            String token;
            synchronized (this) { token = accessToken; }
            b.header("Authorization", "Bearer " + (token == null || token.isBlank() ? config.anonKey() : token));
            if (body != null) b.header("Content-Type", "application/json");
            if (representation) b.header("Prefer", "return=representation");
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(gson.toJson(body));
            b.method(method, publisher);
            HttpResponse<String> response = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            String text = response.body();
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = text == null || text.isBlank() ? "Request failed" : text;
                try {
                    JsonElement errorBody = JsonParser.parseString(text);
                    if (errorBody.isJsonObject()) {
                        JsonObject errorObject = errorBody.getAsJsonObject();
                        if (errorObject.has("error") && errorObject.get("error").isJsonPrimitive())
                            message = errorObject.get("error").getAsString();
                        else if (errorObject.has("message") && errorObject.get("message").isJsonPrimitive())
                            message = errorObject.get("message").getAsString();
                    }
                } catch (RuntimeException ignored) { /* Keep the raw response for non-JSON errors. */ }
                throw new ApiException(message, response.statusCode());
            }
            return text == null || text.isBlank() ? JsonNull.INSTANCE : JsonParser.parseString(text);
        } catch (ApiException e) { throw e; }
        catch (Exception e) { throw new ApiException("Supabase request failed: " + e.getMessage(), e); }
    }
}
