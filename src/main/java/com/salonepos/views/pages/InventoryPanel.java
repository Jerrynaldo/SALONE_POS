package com.salonepos.views.pages;

import com.salonepos.components.*;
import com.salonepos.models.Category;
import com.salonepos.models.Product;
import com.salonepos.repositories.CategoryRepository;
import com.salonepos.repositories.ProductRepository;
import com.salonepos.services.SupabaseClient;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class InventoryPanel extends BasePanel {
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"SKU", "PRODUCT", "CATEGORY", "QUANTITY", "REORDER LEVEL", "STOCK STATUS"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final ProductRepository repository;
    private final CategoryRepository categories;

    public InventoryPanel(com.salonepos.models.AppUser user, SupabaseClient client) {
        repository = new ProductRepository(client);
        categories = new CategoryRepository(client);
        add(pageHeading("Inventory", "Monitor stock levels, category distribution and replenishment needs."), BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        UiKit.styleTable(table);
        JButton refresh = UiKit.secondaryButton("↻  Refresh inventory");
        JPanel card = UiKit.card(new BorderLayout(10, 10));
        JPanel toolbar = UiKit.transparent(new BorderLayout());
        toolbar.add(UiKit.eyebrow("STOCK CONTROL"), BorderLayout.WEST);
        toolbar.add(refresh, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
        refresh.addActionListener(e -> load());
        load();
    }

    private void load() {
        new SwingWorker<InventoryData, Void>() {
            @Override protected InventoryData doInBackground() {
                List<Category> categoryList = categories.findAll();
                List<Product> products = repository.findActive("");
                Map<String, String> names = new HashMap<>();
                for (Category category : categoryList) names.put(category.id(), category.name());
                return new InventoryData(products, names);
            }

            @Override protected void done() {
                try {
                    InventoryData data = get();
                    model.setRowCount(0);
                    for (Product p : data.products()) {
                        model.addRow(new Object[]{p.sku(), p.name(), data.categoryNames().getOrDefault(p.categoryId(), "Uncategorised"),
                                p.quantity(), p.reorderLevel(), p.quantity() <= p.reorderLevel() ? "LOW STOCK" : "HEALTHY"});
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(InventoryPanel.this, rootMessage(ex), "Inventory", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }

    private record InventoryData(List<Product> products, Map<String, String> categoryNames) { }

    @Override public String pageTitle() { return "Inventory"; }
}
