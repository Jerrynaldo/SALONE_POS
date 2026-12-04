package com.salonepos.views.pages;

import com.salonepos.components.*;
import com.salonepos.config.AppConfig;
import com.salonepos.models.*;
import com.salonepos.repositories.ProductRepository;
import com.salonepos.repositories.SalesRepository;
import com.salonepos.services.SalesService;
import com.salonepos.services.SupabaseClient;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class PosPanel extends BasePanel {
    private final AppUser user;
    private final ProductRepository products;
    private final SalesService sales;
    private final AppConfig config;
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"Product ID", "Product", "Unit price", "Qty", "Line total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final List<CartItem> cart = new ArrayList<>();
    private final JLabel total = new JLabel("NLE 0.00");
    private final JLabel itemCount = new JLabel("0 items");
    private final JComboBox<Product> productBox = new JComboBox<>();
    private final JTextField quantity = new JTextField("1", 5);
    private final JTable table = new JTable(model);

    public PosPanel(AppUser user, SupabaseClient client, AppConfig cfg) {
        this.user = user; this.config = cfg; products = new ProductRepository(client); sales = new SalesService(new SalesRepository(client));
        add(pageHeading("Point of sale", "Build a basket, collect payment and complete a customer transaction."), BorderLayout.NORTH);

        JPanel layout = new JPanel(new BorderLayout(14, 0)); layout.setOpaque(false);
        JPanel catalogue = UiKit.card(new BorderLayout(12, 14));
        JPanel catalogueHead = UiKit.transparent(); catalogueHead.setLayout(new BoxLayout(catalogueHead, BoxLayout.Y_AXIS));
        JLabel ct = new JLabel("Add products"); ct.setForeground(UiKit.TEXT); ct.setFont(ct.getFont().deriveFont(Font.BOLD, 15f));
        catalogueHead.add(ct); catalogueHead.add(Box.createVerticalStrut(4)); catalogueHead.add(UiKit.subtitle("Choose an item and quantity to add it to the sale."));
        catalogue.add(catalogueHead, BorderLayout.NORTH);
        JPanel addForm = new JPanel(new GridBagLayout()); addForm.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(5, 4, 5, 4); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        productBox.setPreferredSize(new Dimension(250, 42)); productBox.setFont(productBox.getFont().deriveFont(12f));
        productBox.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Product p) setText(p.name() + "  ·  " + config.currency() + " " + p.unitPrice() + "  ·  Stock " + p.quantity());
                return this;
            }
        });
        UiKit.styleField(quantity, "Qty");
        c.gridx = 0; c.gridy = 0; addForm.add(new JLabel("PRODUCT"), c);
        c.gridx = 0; c.gridy = 1; addForm.add(productBox, c);
        c.gridx = 0; c.gridy = 2; addForm.add(new JLabel("QUANTITY"), c);
        c.gridx = 0; c.gridy = 3; addForm.add(quantity, c);
        JButton add = UiKit.primaryButton("＋  Add to basket"); c.gridy = 4; addForm.add(add, c);
        catalogue.add(addForm, BorderLayout.CENTER);
        JPanel helper = UiKit.transparent(new BorderLayout()); helper.add(UiKit.subtitle("Stock availability is checked before an item is added."), BorderLayout.CENTER); catalogue.add(helper, BorderLayout.SOUTH);

        JPanel basket = UiKit.card(new BorderLayout(12, 12));
        JPanel basketTop = UiKit.transparent(new BorderLayout());
        JPanel basketLabel = UiKit.transparent(); basketLabel.setLayout(new BoxLayout(basketLabel, BoxLayout.Y_AXIS));
        JLabel bt = new JLabel("Current basket"); bt.setForeground(UiKit.TEXT); bt.setFont(bt.getFont().deriveFont(Font.BOLD, 15f));
        basketLabel.add(bt); basketLabel.add(Box.createVerticalStrut(4)); basketLabel.add(itemCount); itemCount.setForeground(UiKit.MUTED); itemCount.setFont(itemCount.getFont().deriveFont(10.5f));
        basketTop.add(basketLabel, BorderLayout.WEST);
        JButton clear = UiKit.secondaryButton("Clear"); basketTop.add(clear, BorderLayout.EAST); basket.add(basketTop, BorderLayout.NORTH);

        table.removeColumn(table.getColumnModel().getColumn(0)); UiKit.styleTable(table);
        basket.add(UiKit.scroll(table), BorderLayout.CENTER);
        JPanel footer = UiKit.transparent(); footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        JPanel controls = UiKit.transparent(new FlowLayout(FlowLayout.LEFT, 6, 0)); JButton remove = UiKit.secondaryButton("Remove selected"); controls.add(remove); footer.add(controls); footer.add(Box.createVerticalStrut(12));
        JPanel summary = UiKit.transparent(new BorderLayout()); summary.add(UiKit.eyebrow("TOTAL DUE"), BorderLayout.WEST);
        total.setForeground(UiKit.PRIMARY); total.setFont(total.getFont().deriveFont(Font.BOLD, 24f)); summary.add(total, BorderLayout.EAST);
        footer.add(summary); footer.add(Box.createVerticalStrut(10));
        JButton checkout = UiKit.primaryButton("Complete sale  →"); checkout.setPreferredSize(new Dimension(200, 46)); footer.add(checkout);
        basket.add(footer, BorderLayout.SOUTH);

        layout.add(catalogue, BorderLayout.WEST); catalogue.setPreferredSize(new Dimension(310, 0));
        layout.add(basket, BorderLayout.CENTER); add(layout, BorderLayout.CENTER);

        add.addActionListener(e -> addToCart()); clear.addActionListener(e -> clearCart()); remove.addActionListener(e -> removeSelected()); checkout.addActionListener(e -> complete(client));
        loadProducts();
    }

    private void loadProducts() {
        new SwingWorker<List<Product>, Void>() {
            protected List<Product> doInBackground() { return products.findActive(""); }
            protected void done() {
                try { for (Product p : get()) if (p.quantity() > 0) productBox.addItem(p); }
                catch (Exception ex) { JOptionPane.showMessageDialog(PosPanel.this, ex.getMessage(), "Could not load products", JOptionPane.ERROR_MESSAGE); }
            }
        }.execute();
    }
    private void addToCart() {
        try {
            Product p = (Product) productBox.getSelectedItem(); int n = Integer.parseInt(quantity.getText().trim());
            if (p == null || n < 1) throw new IllegalArgumentException("Select a product and enter a positive quantity.");
            int already = cart.stream().filter(i -> i.product().id().equals(p.id())).mapToInt(CartItem::quantity).sum();
            if (already + n > p.quantity()) throw new IllegalArgumentException("The requested quantity exceeds available stock.");
            cart.add(new CartItem(p, n)); model.addRow(new Object[]{p.id(), p.name(), p.unitPrice(), n, p.unitPrice().multiply(BigDecimal.valueOf(n))});
            updateTotal(); quantity.setText("1");
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Basket", JOptionPane.WARNING_MESSAGE); }
    }
    private void removeSelected() {
        int row = table.getSelectedRow(); if (row < 0) return; int modelRow = table.convertRowIndexToModel(row);
        if (modelRow >= 0 && modelRow < cart.size()) { cart.remove(modelRow); model.removeRow(modelRow); updateTotal(); }
    }
    private void clearCart() { cart.clear(); model.setRowCount(0); updateTotal(); }
    private void updateTotal() {
        BigDecimal amount = cart.stream().map(CartItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        total.setText(config.currency() + " " + amount.toPlainString());
        int count = cart.stream().mapToInt(CartItem::quantity).sum(); itemCount.setText(count + (count == 1 ? " item" : " items"));
    }
    private void complete(SupabaseClient client) {
        if (cart.isEmpty()) { JOptionPane.showMessageDialog(this, "Add products to the basket before checkout."); return; }
        String[] methods = {"CASH", "MOBILE_MONEY", "CARD"};
        String payment = (String) JOptionPane.showInputDialog(this, "Select the customer's payment method", "Payment", JOptionPane.QUESTION_MESSAGE, null, methods, methods[0]);
        if (payment == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Confirm sale of " + total.getText() + "?", "Complete transaction", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        List<CartItem> saleItems = new ArrayList<>(cart);
        new SwingWorker<SaleResult, Void>() {
            protected SaleResult doInBackground() { return sales.checkout(saleItems, payment, user); }
            protected void done() {
                try { SaleResult r = get(); JOptionPane.showMessageDialog(PosPanel.this, "Sale completed successfully.\nReceipt: " + r.receiptNumber() + "\nTotal: " + config.currency() + " " + r.total(), "Sale complete", JOptionPane.INFORMATION_MESSAGE); clearCart(); loadProducts(); }
                catch (Exception ex) { JOptionPane.showMessageDialog(PosPanel.this, ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage(), "Checkout failed", JOptionPane.ERROR_MESSAGE); }
            }
        }.execute();
    }
    public String pageTitle() { return "Point of Sale"; }
}
