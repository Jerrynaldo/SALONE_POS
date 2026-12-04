package com.salonepos.models;
import java.math.BigDecimal;
public record Product(String id, String sku, String name, String categoryId,
                      BigDecimal unitPrice, int quantity, int reorderLevel, boolean active) {}
