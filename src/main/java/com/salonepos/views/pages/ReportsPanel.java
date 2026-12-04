package com.salonepos.views.pages;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.salonepos.components.*;
import com.salonepos.config.AppConfig;
import com.salonepos.models.AppUser;
import com.salonepos.repositories.AnalyticsRepository;
import com.salonepos.services.SupabaseClient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public final class ReportsPanel extends BasePanel {
    private final AnalyticsRepository analytics;
    private final AppConfig config;
    private final StatCard revenueCard = new StatCard("PERIOD REVENUE", "—");
    private final StatCard transactionsCard = new StatCard("COMPLETED SALES", "—");
    private final StatCard averageCard = new StatCard("AVERAGE ORDER", "—");
    private final StatCard stockValueCard = new StatCard("INVENTORY VALUE", "—");
    private final JLabel status = new JLabel("Loading reporting data…");
    private final JComboBox<String> range = new JComboBox<>(new String[]{"Last 7 days", "Last 30 days", "Last 90 days"});
    private final JPanel trendSlot = UiKit.transparent(new BorderLayout());
    private final JPanel paymentSlot = UiKit.transparent(new BorderLayout());
    private final JPanel productsSlot = UiKit.transparent(new BorderLayout());
    private final JPanel inventorySlot = UiKit.transparent(new BorderLayout());

    public ReportsPanel(AppUser user, SupabaseClient client, AppConfig config) {
        this.analytics = new AnalyticsRepository(client);
        this.config = config;

        JPanel header = UiKit.transparent(new BorderLayout(12, 6));
        JPanel copy = UiKit.transparent();
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.add(heading("Reports & analytics"));
        copy.add(Box.createVerticalStrut(5));
        copy.add(UiKit.subtitle("Explore sales performance, payment mix and inventory value."));
        header.add(copy, BorderLayout.WEST);

        JPanel controls = UiKit.transparent();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        JPanel controlRow = UiKit.transparent(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        range.setFont(range.getFont().deriveFont(11.5f));
        range.setPreferredSize(new Dimension(140, 38));
        JButton refresh = UiKit.secondaryButton("↻  Refresh");
        refresh.addActionListener(e -> loadAnalytics());
        controlRow.add(range); controlRow.add(refresh);
        status.setFont(status.getFont().deriveFont(10.5f));
        status.setForeground(UiKit.MUTED);
        status.setAlignmentX(Component.RIGHT_ALIGNMENT);
        controls.add(controlRow); controls.add(Box.createVerticalStrut(7)); controls.add(status);
        header.add(controls, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel content = UiKit.transparent();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 12));
        metrics.setOpaque(false);
        metrics.add(revenueCard); metrics.add(transactionsCard); metrics.add(averageCard); metrics.add(stockValueCard);
        metrics.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(metrics);
        content.add(Box.createVerticalStrut(16));

        JPanel chartGrid = new JPanel(new GridLayout(2, 2, 14, 14));
        chartGrid.setOpaque(false);
        chartGrid.add(chartCard("Revenue trend", "Daily completed revenue for the selected period", trendSlot));
        chartGrid.add(chartCard("Payment mix", "Revenue grouped by payment method", paymentSlot));
        chartGrid.add(chartCard("Best-selling products", "Units sold by product", productsSlot));
        chartGrid.add(chartCard("Inventory by category", "Current stock units grouped by category", inventorySlot));
        chartGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(chartGrid);
        content.add(Box.createVerticalStrut(12));
        content.add(UiKit.subtitle("Sales totals exclude voided and refunded transactions. Inventory value is based on current quantity × unit price."));
        content.add(Box.createVerticalStrut(8));

        JScrollPane scroll = UiKit.scroll(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);

        revenueCard.setNote("Completed transactions in selected period");
        transactionsCard.setNote("Completed transactions in selected period");
        averageCard.setNote("Revenue divided by completed sales");
        stockValueCard.setNote("Current on-hand retail value");
        range.addActionListener(e -> loadAnalytics());
        loadAnalytics();
    }

    private JPanel chartCard(String title, String subtitle, JComponent slot) {
        JPanel card = UiKit.card(new BorderLayout(8, 10));
        JPanel heading = UiKit.transparent();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiKit.TEXT);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(4));
        heading.add(UiKit.subtitle(subtitle));
        card.add(heading, BorderLayout.NORTH);
        slot.setPreferredSize(new Dimension(460, 235));
        card.add(slot, BorderLayout.CENTER);
        return card;
    }

    private int selectedDays() {
        return switch (range.getSelectedIndex()) {
            case 1 -> 30;
            case 2 -> 90;
            default -> 7;
        };
    }

    private void loadAnalytics() {
        int days = selectedDays();
        status.setText("Refreshing " + days + "-day report…");
        status.setForeground(UiKit.MUTED);
        new SwingWorker<JsonObject, Void>() {
            @Override protected JsonObject doInBackground() { return analytics.load(days); }
            @Override protected void done() {
                try {
                    applyData(get());
                    status.setText("Updated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                } catch (Exception ex) {
                    Throwable cause = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
                    status.setText("Reports unavailable: " + safeMessage(cause));
                    status.setForeground(UiKit.DANGER);
                }
            }
        }.execute();
    }

    private void applyData(JsonObject data) {
        JsonObject summary = object(data, "summary");
        revenueCard.setValue(money(number(summary, "period_revenue")));
        transactionsCard.setValue(NumberFormat.getIntegerInstance(Locale.US).format(number(summary, "period_orders")));
        averageCard.setValue(money(number(summary, "average_order_value")));
        stockValueCard.setValue(money(number(summary, "inventory_value")));

        replace(trendSlot, ModernChartFactory.salesTrend(array(data, "sales_trend"), config.currency(), 235));
        replace(paymentSlot, ModernChartFactory.doughnut(array(data, "payment_mix"), "payment_method", "amount", "PAYMENT", 235));
        replace(productsSlot, ModernChartFactory.horizontalBars(array(data, "top_products"), "product_name", "units_sold", "Units sold", 235));
        replace(inventorySlot, ModernChartFactory.doughnut(array(data, "inventory_by_category"), "category", "units", "STOCK", 235));
    }

    private void replace(JPanel slot, JComponent component) {
        slot.removeAll();
        slot.add(component, BorderLayout.CENTER);
        slot.revalidate();
        slot.repaint();
    }

    private String money(double value) {
        return config.currency() + " " + new DecimalFormat("#,##0.00").format(value);
    }
    private static double number(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return 0;
        try { return value.getAsDouble(); } catch (RuntimeException ignored) { return 0; }
    }
    private static JsonObject object(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
    }
    private static JsonArray array(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : new JsonArray();
    }
    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }

    @Override public String pageTitle() { return "Reports"; }
}
