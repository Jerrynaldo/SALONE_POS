package com.salonepos.models;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CartItemTest {
    @Test void computesLineTotalWithBigDecimal(){
        Product p=new Product("1","SKU1","Rice","",new BigDecimal("12.50"),10,2,true);
        assertEquals(new BigDecimal("37.50"),new CartItem(p,3).lineTotal());
    }
}
