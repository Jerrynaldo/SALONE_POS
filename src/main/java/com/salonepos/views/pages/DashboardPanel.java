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
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/** Compact overview designed to keep key metrics, charts and watchlists visible on a standard desktop. */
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

        // Responsive grid: every row shares the same two-column rhythm and the rows stretch to fill the
        // window, so nothing is clipped on large screens and the page scrolls only when the window is small.
        ScrollBody content = new ScrollBody();
        int gap = 10;

        JPanel metrics = new JPanel(new GridLayout(1, 4, gap, gap));
        metrics.setOpaque(false);
        metrics.add(salesCard);
        metrics.add(ordersCard);
        metrics.add(productsCard);
        metrics.add(lowStockCard);
        addRow(content, metrics, 0, 0.0, gap);

        JPanel mainCharts = new JPanel(new GridLayout(1, 2, gap, gap));
        mainCharts.setOpaque(false);
        mainCharts.add(chartCard("Sales trend", "Daily completed revenue · last 7 days", salesChartSlot, 120));
        mainCharts.add(chartCard("Inventory by category", "Current stock units across active products", inventoryChartSlot, 120));
        addRow(content, mainCharts, 1, 0.33, gap);

        JPanel lower = new JPanel(new GridLayout(1, 2, gap, gap));
        lower.setOpaque(false);
        lower.add(chartCard("Best-selling products", "Units sold over the last 7 days", topProductsSlot, 90));
        lower.add(tableCard("Low-stock watchlist", "Products at or below their reorder level", lowStockModel, 70, 3, 1, 1, 1));
        addRow(content, lower, 2, 0.31, gap);

        addRow(content, tableCard("Recent transactions", "Latest sales visible to your account", recentModel, 70, 1, 1, 1, 1, 1), 3, 0.36, 0);

        JScrollPane scroll = UiKit.scroll(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiKit.CANVAS);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);

        salesCard.setNote("Completed sales today");
        ordersCard.setNote("Completed transactions today");
        productsCard.setNote("Available in the catalogue");
        lowStockCard.setNote("Need replenishment attention");
        loadAnalytics();
    }

    private static void addRow(JPanel body, JComponent row, int index, double weight, int gapBelow) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = index;
        c.weightx = 1;
        c.weighty = weight;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, gapBelow, 0);
        body.add(row, c);
    }

    private static JPanel compactCard() {
        JPanel card = UiKit.card(new BorderLayout(6, 6));
        card.setBorder(new CompoundBorder(new LineBorder(UiKit.BORDER, 1, true), new EmptyBorder(11, 14, 11, 14)));
        return card;
    }

    private JPanel chartCard(String title, String subtitle, JComponent slot, int chartHeight) {
        JPanel card = compactCard();
        card.add(cardHeading(title, subtitle), BorderLayout.NORTH);
        // Small baseline size only: the grid decides the real size, so charts shrink and grow with the window.
        slot.setPreferredSize(new Dimension(200, chartHeight));
        card.add(slot, BorderLayout.CENTER);
        return card;
    }

    private JPanel tableCard(String title, String subtitle, DefaultTableModel model, int height, int... columnWeights) {
        JPanel card = compactCard();
        card.add(cardHeading(title, subtitle), BorderLayout.NORTH);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        UiKit.styleTable(table);
        table.setRowHeight(26);
        table.getTableHeader().setPreferredSize(new Dimension(0, 28));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        for (int i = 0; i < columnWeights.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columnWeights[i] * 100);
        }
        JScrollPane pane = UiKit.scroll(table);
        pane.setBorder(BorderFactory.createLineBorder(UiKit.GRID, 1));
        pane.setPreferredSize(new Dimension(200, height));
        pane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        card.add(pane, BorderLayout.CENTER);
        return card;
    }

    private static JPanel cardHeading(String title, String subtitle) {
        JPanel heading = UiKit.transparent();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiKit.TEXT);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 13f));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitleLabel = UiKit.subtitle(subtitle);
        subtitleLabel.setFont(subtitleLabel.getFont().deriveFont(Font.PLAIN, 11f));
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(2));
        heading.add(subtitleLabel);
        return heading;
    }

    /** Body that always matches the window width, and matches its height too unless the window is too short to fit everything. */
    private static final class ScrollBody extends JPanel implements Scrollable {
        ScrollBody() {
            super(new GridBagLayout());
            setOpaque(false);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(40, visible.height - 40);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport viewport && viewport.getHeight() >= getPreferredSize().height;
        }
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

        replace(salesChartSlot, ModernChartFactory.salesTrend(array(data, "sales_trend"), config.currency(), 120));
        replace(inventoryChartSlot, ModernChartFactory.doughnut(array(data, "inventory_by_category"), "category", "units", "STOCK", 120));
        replace(topProductsSlot, ModernChartFactory.horizontalBars(array(data, "top_products"), "product_name", "units_sold", "Units sold", 90));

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
