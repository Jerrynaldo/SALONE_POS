package com.salonepos.repositories;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.salonepos.models.Category;
import com.salonepos.services.SupabaseClient;

import java.util.ArrayList;
import java.util.List;

/** Read/write access to categories. RLS restricts category mutations to ADMIN and MANAGER. */
public final class CategoryRepository {
    private final SupabaseClient client;

    public CategoryRepository(SupabaseClient client) { this.client = client; }

    public List<Category> findAll() {
        JsonElement response = client.get("categories", "select=id,name,description&order=name.asc");
        List<Category> categories = new ArrayList<>();
        if (response != null && response.isJsonArray()) {
            for (JsonElement element : response.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                categories.add(new Category(string(row, "id"), string(row, "name"), string(row, "description")));
            }
        }
        return categories;
    }

    public void save(Category category) {
        String name = category.name().trim();
        if (name.length() < 2 || name.length() > 80) {
            throw new IllegalArgumentException("Category name must contain between 2 and 80 characters.");
        }
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        body.addProperty("description", category.description().trim());
        if (category.id().isBlank()) {
            client.post("/rest/v1/categories", body, true);
        } else {
            client.patch("/rest/v1/categories?id=eq." + category.id(), body);
        }
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }
}
