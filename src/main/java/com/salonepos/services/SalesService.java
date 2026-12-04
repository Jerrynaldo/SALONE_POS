package com.salonepos.services;
import com.salonepos.models.*;
import com.salonepos.repositories.SalesRepository;
import com.salonepos.security.AuthorizationService;
import java.util.List;

public final class SalesService {
    private final SalesRepository repo; private final AuthorizationService auth=new AuthorizationService();
    public SalesService(SalesRepository repo){this.repo=repo;}
    public SaleResult checkout(List<CartItem> items,String payment,AppUser user){
        if(!auth.canProcessSales(user.role())) throw new SecurityException("Not permitted to process sales.");
        if(items==null||items.isEmpty()) throw new IllegalArgumentException("The cart is empty.");
        for(CartItem i:items) if(i.quantity()<1) throw new IllegalArgumentException("Quantity must be at least one.");
        return repo.checkout(items,payment);
    }
}
