package com.salonepos.repositories;
import com.google.gson.*;
import com.salonepos.models.*;
import com.salonepos.services.SupabaseClient;
import java.math.BigDecimal;
import java.util.List;

public final class SalesRepository {
    private final SupabaseClient client;
    public SalesRepository(SupabaseClient client) { this.client=client; }
    public SaleResult checkout(List<CartItem> items, String paymentMethod) {
        JsonObject payload=new JsonObject(); JsonArray lines=new JsonArray();
        for (CartItem item:items) {
            JsonObject line=new JsonObject(); line.addProperty("product_id",item.product().id());
            line.addProperty("quantity",item.quantity()); lines.add(line);
        }
        payload.add("items",lines); payload.addProperty("payment_method",paymentMethod);
        JsonElement result=client.rpc("process_sale",payload);
        JsonObject o=result.isJsonArray()?result.getAsJsonArray().get(0).getAsJsonObject():result.getAsJsonObject();
        return new SaleResult(o.get("sale_id").getAsString(),o.get("receipt_number").getAsString(),
                new BigDecimal(o.get("total_amount").getAsString()),o.get("status").getAsString());
    }
}
