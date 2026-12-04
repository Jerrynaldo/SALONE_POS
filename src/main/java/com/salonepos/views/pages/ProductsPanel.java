package com.salonepos.views.pages;

import com.salonepos.components.*;
import com.salonepos.config.AppConfig;
import com.salonepos.models.*;
import com.salonepos.repositories.CategoryRepository;
import com.salonepos.repositories.ProductRepository;
import com.salonepos.services.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProductsPanel extends BasePanel {
    private final AppUser user;
    private final ProductService service;
    private final CategoryRepository categoryRepository;
    private final AppConfig config;
    private final DefaultTableModel model;
    private final JTable table;
    private final List<Category> categories = new ArrayList<>();
    private final Map<String, String> categoryNames = new HashMap<>();

    public ProductsPanel(AppUser user, SupabaseClient client, AppConfig config) {
        this.user = user;
        this.config = config;
        service = new ProductService(new ProductRepository(client));
        categoryRepository = new CategoryRepository(client);
        refreshCategories(false);

        add(pageHeading("Products", "Manage your catalogue, categories, pricing and available stock."), BorderLayout.NORTH);
        model = new DefaultTableModel(new Object[]{"SKU", "PRODUCT NAME", "CATEGORY", "UNIT PRICE (" + config.currency() + ")", "IN STOCK", "REORDER AT"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        UiKit.styleTable(table);

        JTextField search = new JTextField(20);
        UiKit.styleField(search, "Search by product name or SKU");
        JButton find = UiKit.secondaryButton("Search");
        JButton refresh = UiKit.secondaryButton("↻  Refresh");
        JPanel tools = UiKit.transparent(new FlowLayout(FlowLayout.LEFT, 7, 0));
        tools.add(search);
        tools.add(find);
        tools.add(refresh);
        if (user.role() != UserRole.CASHIER) {
            JButton categoriesButton = UiKit.secondaryButton("▦  Categories");
            categoriesButton.addActionListener(e -> manageCategories());
            JButton add = UiKit.primaryButton("＋  Add product");
            add.addActionListener(e -> createProduct());
            tools.add(categoriesButton);
            tools.add(add);
        }

        JPanel card = UiKit.card(new BorderLayout(8, 10));
        card.add(tools, BorderLayout.NORTH);
        JScrollPane scroll = UiKit.scroll(table);
        scroll.setPreferredSize(new Dimension(700, 420));
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        find.addActionListener(e -> load(search.getText()));
        search.addActionListener(e -> load(search.getText()));
        refresh.addActionListener(e -> { refreshCategories(true); load(""); });
        load("");
    }

    private void load(String q) {
        new SwingWorker<List<Product>, Void>() {
            @Override protected List<Product> doInBackground() { return service.search(q); }
            @Override protected void done() {
                try {
                    model.setRowCount(0);
                    for (Product p : get()) {
                        model.addRow(new Object[]{p.sku(), p.name(), categoryNames.getOrDefault(p.categoryId(), "Uncategorised"),
                                p.unitPrice(), p.quantity(), p.reorderLevel()});
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ProductsPanel.this, rootMessage(ex), "Products", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void createProduct() {
        JTextField sku = new JTextField();
        JTextField name = new JTextField();
        JTextField price = new JTextField();
        JTextField qty = new JTextField("0");
        JTextField reorder = new JTextField("5");
        UiKit.styleField(sku, "e.g. SKU-001");
        UiKit.styleField(name, "Product name");
        UiKit.styleField(price, "0.00");
        UiKit.styleField(qty, "Opening stock");
        UiKit.styleField(reorder, "Reorder threshold");

        JComboBox<Category> category = new JComboBox<>();
        category.addItem(Category.uncategorised());
        for (Category item : categories) category.addItem(item);
        category.setPreferredSize(new Dimension(230, 40));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 9));
        form.add(new JLabel("SKU")); form.add(sku);
        form.add(new JLabel("Product name")); form.add(name);
        form.add(new JLabel("Category")); form.add(category);
        form.add(new JLabel("Unit price (" + config.currency() + ")")); form.add(price);
        form.add(new JLabel("Opening quantity")); form.add(qty);
        form.add(new JLabel("Reorder level")); form.add(reorder);

        if (JOptionPane.showConfirmDialog(this, form, "Add a product", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            Category selected = (Category) category.getSelectedItem();
            String categoryId = selected == null ? "" : selected.id();
            Product product = new Product("", sku.getText().trim(), name.getText().trim(), categoryId,
                    new BigDecimal(price.getText().trim()), Integer.parseInt(qty.getText().trim()),
                    Integer.parseInt(reorder.getText().trim()), true);
            service.save(product, user);
            load("");
            JOptionPane.showMessageDialog(this, "Product saved successfully under "
                    + (selected == null ? "Uncategorised" : selected.name()) + ".", "Product saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, rootMessage(ex), "Could not save product", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void manageCategories() {
        if (user.role() == UserRole.CASHIER) {
            JOptionPane.showMessageDialog(this, "Only administrators and managers can manage product categories.", "Access restricted", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Product categories", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setMinimumSize(new Dimension(590, 390));
        dialog.setSize(650, 430);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(UiKit.CANVAS);

        DefaultTableModel categoryModel = new DefaultTableModel(new Object[]{"CATEGORY", "DESCRIPTION"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable categoryTable = new JTable(categoryModel);
        UiKit.styleTable(categoryTable);
        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JLabel help = UiKit.subtitle("Create and rename categories used to organise products and power inventory charts.");
        JPanel header = UiKit.transparent();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(UiKit.title("Product categories"));
        header.add(Box.createVerticalStrut(5));
        header.add(help);

        Runnable reload = () -> {
            try {
                List<Category> latest = categoryRepository.findAll();
                categories.clear();
                categories.addAll(latest);
                categoryNames.clear();
                for (Category c : categories) categoryNames.put(c.id(), c.name());
                categoryModel.setRowCount(0);
                for (Category c : categories) categoryModel.addRow(new Object[]{c.name(), c.description()});
                load("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, rootMessage(ex), "Could not load categories", JOptionPane.ERROR_MESSAGE);
            }
        };

        JButton add = UiKit.primaryButton("＋  Add category");
        JButton edit = UiKit.secondaryButton("Rename / edit");
        JButton close = UiKit.secondaryButton("Close");
        add.addActionListener(e -> editCategory(dialog, null, reload));
        edit.addActionListener(e -> {
            int row = categoryTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(dialog, "Select a category first.", "Categories", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            editCategory(dialog, categories.get(categoryTable.convertRowIndexToModel(row)), reload);
        });
        close.addActionListener(e -> dialog.dispose());

        JPanel actions = UiKit.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(add); actions.add(edit); actions.add(close);
        JPanel body = UiKit.card(new BorderLayout(8, 8));
        body.add(UiKit.scroll(categoryTable), BorderLayout.CENTER);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(UiKit.CANVAS);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));
        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        reload.run();
        dialog.setVisible(true);
    }

    private void editCategory(Window owner, Category existing, Runnable afterSave) {
        JTextField name = new JTextField(existing == null ? "" : existing.name());
        JTextField description = new JTextField(existing == null ? "" : existing.description());
        UiKit.styleField(name, "e.g. Bakery");
        UiKit.styleField(description, "Optional description");
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Category name")); form.add(name);
        form.add(new JLabel("Description")); form.add(description);
        String title = existing == null ? "Create category" : "Edit category";
        if (JOptionPane.showConfirmDialog(owner, form, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            Category category = new Category(existing == null ? "" : existing.id(), name.getText().trim(), description.getText().trim());
            categoryRepository.save(category);
            afterSave.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(owner, rootMessage(ex), "Could not save category", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refreshCategories(boolean showError) {
        try {
            categories.clear();
            categories.addAll(categoryRepository.findAll());
            categoryNames.clear();
            for (Category category : categories) categoryNames.put(category.id(), category.name());
        } catch (Exception ex) {
            if (showError) JOptionPane.showMessageDialog(this, rootMessage(ex), "Categories", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current) current = current.getCause();
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }

    @Override public String pageTitle() { return "Products"; }
}
