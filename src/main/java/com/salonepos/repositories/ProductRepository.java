package com.salonepos.repositories;
import com.google.gson.*;
import com.salonepos.models.Product;
import com.salonepos.services.SupabaseClient;
import java.math.BigDecimal;
import java.util.*;

public final class ProductRepository {
    private final SupabaseClient client;
    public ProductRepository(SupabaseClient client) { this.client = client; }
    public List<Product> findActive(String search) {
        String q = "select=id,sku,name,category_id,unit_price,quantity,reorder_level,is_active&is_active=eq.true&order=name.asc";
        if (search != null && !search.isBlank()) q += "&name=ilike.*" + search.trim().replace("*","") + "*";
        JsonElement result = client.get("products", q);
        List<Product> out = new ArrayList<>();
        if (result != null && result.isJsonArray()) for (JsonElement e : result.getAsJsonArray()) {
            JsonObject o=e.getAsJsonObject();
            out.add(new Product(s(o,"id"),s(o,"sku"),s(o,"name"),s(o,"category_id"),
                new BigDecimal(s(o,"unit_price")), i(o,"quantity"), i(o,"reorder_level"), b(o,"is_active")));
        }
        return out;
    }
    public void save(Product p) {
        JsonObject o=new JsonObject(); o.addProperty("sku",p.sku()); o.addProperty("name",p.name());
        if (p.categoryId()!=null && !p.categoryId().isBlank()) o.addProperty("category_id",p.categoryId());
        o.addProperty("unit_price",p.unitPrice()); o.addProperty("quantity",p.quantity()); o.addProperty("reorder_level",p.reorderLevel());
        if (p.id()==null || p.id().isBlank()) client.post("/rest/v1/products",o,true);
        else client.patch("/rest/v1/products?id=eq."+p.id(),o);
    }
    public void deactivate(String id) { JsonObject o=new JsonObject(); o.addProperty("is_active",false); client.patch("/rest/v1/products?id=eq."+id,o); }
    private static String s(JsonObject o,String k){return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():"";}
    private static int i(JsonObject o,String k){return o.has(k)?o.get(k).getAsInt():0;}
    private static boolean b(JsonObject o,String k){return o.has(k)&&o.get(k).getAsBoolean();}
}
