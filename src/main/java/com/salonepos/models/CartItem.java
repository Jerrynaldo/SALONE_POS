package com.salonepos.models;
import java.math.BigDecimal;
public record CartItem(Product product, int quantity) {
    public BigDecimal lineTotal() { return product.unitPrice().multiply(BigDecimal.valueOf(quantity)); }
}
