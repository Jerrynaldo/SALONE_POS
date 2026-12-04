package com.salonepos.services;
import com.salonepos.models.*;
import com.salonepos.repositories.ProductRepository;
import com.salonepos.security.AuthorizationService;
import java.util.List;

public final class ProductService {
    private final ProductRepository repo; private final AuthorizationService auth=new AuthorizationService();
    public ProductService(ProductRepository repo) { this.repo=repo; }
    public List<Product> search(String q) { return repo.findActive(q); }
    public void save(Product p, AppUser user) {
        if (!auth.canManageProducts(user.role())) throw new SecurityException("You are not permitted to manage products.");
        if (p.name()==null || p.name().isBlank() || p.sku()==null || p.sku().isBlank()) throw new IllegalArgumentException("Product name and SKU are required.");
        if (p.unitPrice()==null || p.unitPrice().signum()<0 || p.quantity()<0 || p.reorderLevel()<0) throw new IllegalArgumentException("Price and stock values must be non-negative.");
        repo.save(p);
    }
    public void deactivate(String id, AppUser user) {
        if (!auth.canManageProducts(user.role())) throw new SecurityException("You are not permitted to deactivate products.");
        repo.deactivate(id);
    }
}
