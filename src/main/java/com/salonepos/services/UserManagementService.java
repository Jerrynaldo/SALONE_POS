package com.salonepos.services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.salonepos.models.ManagedUser;
import com.salonepos.models.UserRole;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Administrative user operations performed by the protected manage-users Edge Function. */
public final class UserManagementService {
    private static final String FUNCTION = "manage-users";
    private final SupabaseClient client;

    public UserManagementService(SupabaseClient client) {
        this.client = client;
    }

    public List<ManagedUser> listUsers() {
        JsonObject request = new JsonObject();
        request.addProperty("action", "list");
        JsonObject response = requireObject(client.invokeFunction(FUNCTION, request),
                "The user-management function returned an empty response.");
        if (response.has("error")) {
            throw new ApiException(errorMessage(response, "The server could not load staff accounts."), 500);
        }
        if (!response.has("users") || !response.get("users").isJsonArray()) {
            throw new ApiException("The user-management function returned an invalid staff list. Check that the latest manage-users function is deployed.", 502);
        }

        JsonArray users = response.getAsJsonArray("users");
        List<ManagedUser> result = new ArrayList<>();
        for (JsonElement element : users) {
            if (!element.isJsonObject()) {
                throw new ApiException("The staff list contains an invalid account record.", 502);
            }
            result.add(parseVerifiedUser(element.getAsJsonObject(), null));
        }
        return result;
    }

    public ManagedUser createUser(String fullName, String email, String password, UserRole role) {
        JsonObject request = new JsonObject();
        request.addProperty("action", "create");
        request.addProperty("fullName", fullName.trim());
        request.addProperty("email", email.trim());
        request.addProperty("password", password);
        request.addProperty("role", role.name());

        JsonElement raw = client.invokeFunction(FUNCTION, request);
        JsonObject response = requireObject(raw,
                "The server returned no account-creation result. No success can be confirmed.");
        if (response.has("error")) {
            throw new ApiException(errorMessage(response, "The server rejected the account-creation request."), 400);
        }

        // Never treat {"success":true}, an empty object, or a generic function response as account creation.
        if (!response.has("ok") || !response.get("ok").getAsBoolean()
                || !response.has("user") || !response.get("user").isJsonObject()) {
            throw new ApiException(
                    "The manage-users function did not return a verified staff profile. The application has NOT confirmed account creation. " +
                    "Check the function deployment and its Logs, then compare the Supabase project URL used by IntelliJ with the project open in your dashboard.",
                    502);
        }

        ManagedUser created = parseVerifiedUser(response.getAsJsonObject("user"), role);
        if (!created.email().equalsIgnoreCase(email.trim())) {
            throw new ApiException("The server returned a different email address than the one submitted. The account was not confirmed in the application.", 502);
        }
        if (!created.fullName().equals(fullName.trim())) {
            throw new ApiException("The server returned a different staff name than the one submitted. The account was not confirmed in the application.", 502);
        }
        return created;
    }

    public void setActive(String userId, boolean active) {
        JsonObject request = new JsonObject();
        request.addProperty("action", "set_active");
        request.addProperty("userId", userId);
        request.addProperty("active", active);
        requireSuccess(client.invokeFunction(FUNCTION, request), "The account status was not updated.");
    }

    public void setRole(String userId, UserRole role) {
        JsonObject request = new JsonObject();
        request.addProperty("action", "set_role");
        request.addProperty("userId", userId);
        request.addProperty("role", role.name());
        requireSuccess(client.invokeFunction(FUNCTION, request), "The staff role was not updated.");
    }

    private static void requireSuccess(JsonElement raw, String fallback) {
        JsonObject response = requireObject(raw, fallback);
        if (response.has("error")) throw new ApiException(errorMessage(response, fallback), 400);
        if (!response.has("ok") || !response.get("ok").getAsBoolean()) {
            throw new ApiException("The server did not confirm that the requested change was saved.", 502);
        }
    }

    private static ManagedUser parseVerifiedUser(JsonObject item, UserRole expectedRole) {
        String id = string(item, "id");
        String email = string(item, "email");
        String fullName = string(item, "full_name");
        String roleText = string(item, "role");
        String createdAt = string(item, "created_at");
        boolean active = item.has("is_active") && item.get("is_active").isJsonPrimitive()
                && item.get("is_active").getAsBoolean();

        try {
            UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new ApiException("The server response did not contain a valid Supabase user ID. The account was not confirmed.", 502);
        }
        if (email.isBlank() || fullName.isBlank() || roleText.isBlank() || createdAt.isBlank()) {
            throw new ApiException("The server response is missing required profile fields. The account was not confirmed.", 502);
        }
        UserRole role = UserRole.from(roleText);
        if (!role.name().equalsIgnoreCase(roleText)) {
            throw new ApiException("The server returned an unrecognised staff role.", 502);
        }
        if (expectedRole != null && role != expectedRole) {
            throw new ApiException("The staff account was created with a different role than requested. Check the Supabase profile before retrying.", 502);
        }
        return new ManagedUser(id, email, fullName, role, active, createdAt);
    }

    private static JsonObject requireObject(JsonElement value, String message) {
        if (value == null || !value.isJsonObject()) throw new ApiException(message, 502);
        return value.getAsJsonObject();
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) && !object.get(key).isJsonNull() && object.get(key).isJsonPrimitive()
                ? object.get(key).getAsString() : "";
    }

    private static String errorMessage(JsonObject response, String fallback) {
        String message = string(response, "error");
        return message.isBlank() ? fallback : message;
    }
}
