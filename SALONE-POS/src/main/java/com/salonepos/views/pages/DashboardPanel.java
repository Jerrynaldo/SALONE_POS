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
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/** Responsive, scrollable dashboard with balanced analytics cards and readable data tables. */
public final class DashboardPanel extends BasePanel {
    private final AnalyticsRepository analytics;
    private final AppConfig config;
    private final StatCard salesCard = new StatCard("TODAY'S SALES", "—");
    private final StatCard ordersCard = new StatCard("ORDERS TODAY", "—");
    private final StatCard productsCard = new StatCard("ACTIVE PRODUCTS", "—");
    private final StatCard lowStockCard = new StatCard("LOW-STOCK ITEMS", "—");
    private final JLabel status = new JLabel("Loading live business data…");
    private final Timer autoRefresh = new Timer(60_000, event -> loadAnalytics());
    private final JPanel salesChartSlot = UiKit.transparent(new BorderLayout());
    private final JPanel inventoryChartSlot = UiKit.transparent(new BorderLayout());
    private final JPanel topProductsSlot = UiKit.transparent(new BorderLayout());
    private final DefaultTableModel recentModel = new DefaultTableModel(
            new Object[]{"RECEIPT", "TIME", "TOTAL", "PAYMENT", "STATUS"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DefaultTableModel lowStockModel = new DefaultTableModel(
            new Object[]{"PRODUCT", "SKU", "IN STOCK", "REORDER AT"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public DashboardPanel(AppUser user, SupabaseClient client, AppConfig config) {
        this.analytics = new AnalyticsRepository(client);
        this.config = config;
        setLayout(new BorderLayout(8, 8));
        // Reduce the wide gutter between the workspace edge and dashboard content.
        setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel header = UiKit.transparent(new BorderLayout(10, 4));
        JPanel copy = UiKit.transparent();
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        int hour = LocalDateTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        JLabel greetingLabel = heading(greeting + ", " + user.fullName());
        greetingLabel.setFont(greetingLabel.getFont().deriveFont(Font.BOLD, 22f));
        copy.add(greetingLabel);
        copy.add(Box.createVerticalStrut(2));
        copy.add(UiKit.subtitle("Your business at a glance. Live figures from your POS records."));
        header.add(copy, BorderLayout.WEST);

        JPanel actions = UiKit.transparent();
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        JButton refresh = UiKit.secondaryButton("↻  Refresh data");
        refresh.setAlignmentX(Component.RIGHT_ALIGNMENT);
        refresh.addActionListener(e -> loadAnalytics());
        status.setFont(status.getFont().deriveFont(9.5f));
        status.setForeground(UiKit.MUTED);
        status.setAlignmentX(Component.RIGHT_ALIGNMENT);
        actions.add(refresh);
        actions.add(Box.createVerticalStrut(4));
        actions.add(status);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel content = UiKit.transparent();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 8, 8));
        metrics.setOpaque(false);
        metrics.add(salesCard);
        metrics.add(ordersCard);
        metrics.add(productsCard);
        metrics.add(lowStockCard);
        metrics.setAlignmentX(Component.LEFT_ALIGNMENT);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        metrics.setPreferredSize(new Dimension(900, 82));
        content.add(metrics);
        content.add(Box.createVerticalStrut(10));

        JPanel mainCharts = new JPanel(new GridLayout(1, 2, 8, 8));
        mainCharts.setOpaque(false);
        mainCharts.add(chartCard("Sales trend", "Daily completed revenue · last 7 days", salesChartSlot, 150));
        mainCharts.add(chartCard("Inventory by category", "Current stock units across active products", inventoryChartSlot, 150));
        mainCharts.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainCharts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        mainCharts.setPreferredSize(new Dimension(1100, 220));
        content.add(mainCharts);
        content.add(Box.createVerticalStrut(10));

        JPanel lower = new JPanel(new GridLayout(1, 2, 8, 8));
        lower.setOpaque(false);
        lower.add(chartCard("Best-selling products", "Units sold over the last 7 days", topProductsSlot, 125));
        lower.add(tableCard("Low-stock watchlist", "Products at or below their reorder level", lowStockModel, 4, 120));
        lower.setAlignmentX(Component.LEFT_ALIGNMENT);
        lower.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        lower.setPreferredSize(new Dimension(1100, 190));
        content.add(lower);
        content.add(Box.createVerticalStrut(10));

        content.add(tableCard("Recent transactions", "Latest sales visible to your account", recentModel, 5, 130));
        content.add(Box.createVerticalStrut(8));

        JScrollPane scroll = UiKit.scroll(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);

        salesCard.setNote("Completed sales today");
        ordersCard.setNote("Completed transactions today");
        productsCard.setNote("Available in the catalogue");
        lowStockCard.setNote("Need replenishment attention");
        loadAnalytics();
    }

    private JPanel chartCard(String title, String subtitle, JComponent slot, int chartHeight) {
        JPanel card = UiKit.card(new BorderLayout(6, 6));
        JPanel heading = UiKit.transparent();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiKit.TEXT);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12f));
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(2));
        heading.add(UiKit.subtitle(subtitle));
        card.add(heading, BorderLayout.NORTH);
        slot.setPreferredSize(new Dimension(420, chartHeight));
        card.setPreferredSize(new Dimension(600, chartHeight + 62));
        card.setMinimumSize(new Dimension(320, chartHeight + 62));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.BORDER),
                new EmptyBorder(12, 14, 10, 14)));
        card.add(slot, BorderLayout.CENTER);
        return card;
    }

    private JPanel tableCard(String title, String subtitle, DefaultTableModel model, int visibleRows, int height) {
        JPanel card = UiKit.card(new BorderLayout(6, 5));
        JPanel heading = UiKit.transparent();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiKit.TEXT);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12f));
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(2));
        heading.add(UiKit.subtitle(subtitle));
        card.add(heading, BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        UiKit.styleTable(table);
        table.setRowHeight(27);
        table.setIntercellSpacing(new Dimension(0, 1));
        JScrollPane pane = UiKit.scroll(table);
        pane.setPreferredSize(new Dimension(520, height));
        pane.setMinimumSize(new Dimension(280, Math.min(100, height)));
        pane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        card.setPreferredSize(new Dimension(900, height + 66));
        card.setMinimumSize(new Dimension(320, height + 66));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.BORDER),
                new EmptyBorder(12, 14, 10, 14)));
        card.add(pane, BorderLayout.CENTER);
        return card;
    }

    @Override public void addNotify() {
        super.addNotify();
        if (!autoRefresh.isRunning()) autoRefresh.start();
    }

    @Override public void removeNotify() {
        autoRefresh.stop();
        super.removeNotify();
    }

    private void loadAnalytics() {
        status.setText("Refreshing live data…");
        status.setForeground(UiKit.MUTED);
        new SwingWorker<JsonObject, Void>() {
            @Override protected JsonObject doInBackground() { return analytics.load(7); }
            @Override protected void done() {
                try {
                    applyData(get());
                    status.setText("Updated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                    status.setForeground(UiKit.MUTED);
                } catch (Exception ex) {
                    Throwable cause = unwrap(ex);
                    status.setText("Analytics unavailable: " + safeMessage(cause));
                    status.setForeground(UiKit.DANGER);
                }
            }
        }.execute();
    }

    private void applyData(JsonObject data) {
        JsonObject summary = object(data, "summary");
        salesCard.setValue(money(number(summary, "today_revenue")));
        ordersCard.setValue(integer(summary, "today_orders"));
        productsCard.setValue(integer(summary, "active_products"));
        lowStockCard.setValue(integer(summary, "low_stock_items"));

        replace(salesChartSlot, ModernChartFactory.salesTrend(array(data, "sales_trend"), config.currency(), 150));
        replace(inventoryChartSlot, ModernChartFactory.doughnut(array(data, "inventory_by_category"), "category", "units", "STOCK", 150));
        replace(topProductsSlot, ModernChartFactory.horizontalBars(array(data, "top_products"), "product_name", "units_sold", "Units sold", 125));

        recentModel.setRowCount(0);
        for (JsonElement element : array(data, "recent_sales")) {
            if (!element.isJsonObject()) continue;
            JsonObject row = element.getAsJsonObject();
            recentModel.addRow(new Object[]{string(row, "receipt_number"), displayDate(string(row, "created_at")),
                    money(number(row, "total_amount")), string(row, "payment_method"), string(row, "status")});
        }

        lowStockModel.setRowCount(0);
        for (JsonElement element : array(data, "low_stock_products")) {
            if (!element.isJsonObject()) continue;
            JsonObject row = element.getAsJsonObject();
            lowStockModel.addRow(new Object[]{string(row, "name"), string(row, "sku"),
                    integer(row, "quantity"), integer(row, "reorder_level")});
        }
    }

    private void replace(JPanel slot, JComponent component) {
        slot.removeAll();
        slot.add(component, BorderLayout.CENTER);
        slot.revalidate();
        slot.repaint();
    }

    private String money(double value) { return config.currency() + " " + new DecimalFormat("#,##0.00").format(value); }
    private static String integer(JsonObject object, String key) { return NumberFormat.getIntegerInstance(Locale.US).format(number(object, key)); }
    private static double number(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return 0;
        try { return value.getAsDouble(); } catch (RuntimeException ignored) { return 0; }
    }
    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }
    private static JsonObject object(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
    }
    private static JsonArray array(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonArray() ? value.getAsJsonArray() : new JsonArray();
    }
    private static String displayDate(String value) {
        if (value == null) return "";
        return value.length() >= 16 ? value.substring(0, 16).replace('T', ' ') : value;
    }
    private static Throwable unwrap(Throwable error) {
        if (error instanceof ExecutionException && error.getCause() != null) return error.getCause();
        return error;
    }
    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }

    @Override public String pageTitle() { return "Dashboard"; }
}
