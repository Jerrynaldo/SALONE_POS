package com.salonepos.repositories;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.salonepos.services.SupabaseClient;

/** Loads database-calculated analytics through the protected get_pos_analytics RPC. */
public final class AnalyticsRepository {
    private final SupabaseClient client;

    public AnalyticsRepository(SupabaseClient client) {
        this.client = client;
    }

    public JsonObject load(int days) {
        JsonObject request = new JsonObject();
        request.addProperty("p_days", days);

        JsonElement response = client.rpc("get_pos_analytics", request);
        if (response == null || response.isJsonNull()) {
            throw new IllegalStateException("The analytics function returned an empty response.");
        }

        // PostgREST normally returns the JSONB object directly. Accept a one-row
        // array as well, to remain tolerant of a table-shaped RPC response.
        if (response.isJsonArray()) {
            JsonArray rows = response.getAsJsonArray();
            if (rows.isEmpty()) {
                throw new IllegalStateException("The analytics function returned no result row.");
            }
            response = rows.get(0);
        }

        if (!response.isJsonObject()) {
            throw new IllegalStateException("The analytics function returned an unexpected response format.");
        }

        JsonObject result = response.getAsJsonObject();
        if (!result.has("summary") || !result.get("summary").isJsonObject()) {
            throw new IllegalStateException("The analytics response is missing its summary. Check the deployed get_pos_analytics function.");
        }
        return result;
    }
}
