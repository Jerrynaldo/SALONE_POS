package com.salonepos.components;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.CenterTextMode;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.RingPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.renderer.category.StandardBarPainter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Consistent, polished JFreeChart components for dashboard and reports. */
public final class ModernChartFactory {
    private static final Color[] PALETTE = {
            new Color(7, 77, 54), new Color(38, 139, 96), new Color(119, 177, 145),
            new Color(219, 168, 83), new Color(92, 123, 155), new Color(169, 139, 183),
            new Color(202, 119, 103), new Color(146, 160, 151)
    };

    private ModernChartFactory() { }

    public static JComponent salesTrend(JsonArray rows, String currency, int height) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (rows != null) {
            for (JsonElement element : rows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                String date = string(row, "date");
                String label = formatDate(date);
                dataset.addValue(number(row, "revenue"), "Revenue", label);
            }
        }
        if (dataset.getColumnCount() == 0) return emptyState("No completed sales in this period", "Once a sale is completed, the revenue trend will appear here.", height);

        JFreeChart chart = ChartFactory.createLineChart(null, null, "Revenue (" + currency + ")", dataset,
                PlotOrientation.VERTICAL, false, true, false);
        styleCategory(chart);
        CategoryPlot plot = chart.getCategoryPlot();
        LineAndShapeRenderer renderer = new LineAndShapeRenderer(true, true);
        renderer.setSeriesPaint(0, UiKit.PRIMARY);
        renderer.setSeriesStroke(0, new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesShape(0, new Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesFillPaint(0, UiKit.PRIMARY);
        renderer.setUseFillPaint(true);
        plot.setRenderer(renderer);
        ((NumberAxis) plot.getRangeAxis()).setNumberFormatOverride(new DecimalFormat("#,##0.##"));
        CategoryAxis axis = plot.getDomainAxis();
        axis.setCategoryMargin(0.28);
        axis.setLowerMargin(0.04);
        axis.setUpperMargin(0.04);
        ChartPanel panel = chartPanel(chart, height);
        return panel;
    }

    public static JComponent doughnut(JsonArray rows, String labelKey, String valueKey, String centerText, int height) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        if (rows != null) {
            for (JsonElement element : rows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                String label = string(row, labelKey);
                double value = number(row, valueKey);
                if (!label.isBlank() && value > 0) dataset.setValue(label, value);
            }
        }
        if (dataset.getItemCount() == 0) return emptyState("No distribution data yet", "This chart will populate from the current database records.", height);

        JFreeChart chart = ChartFactory.createRingChart(null, dataset, true, true, false);
        chart.setBackgroundPaint(UiKit.SURFACE);
        RingPlot plot = (RingPlot) chart.getPlot();
        plot.setBackgroundPaint(UiKit.SURFACE);
        plot.setOutlineVisible(false);
        plot.setSectionDepth(0.28);
        plot.setSeparatorsVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelGenerator(null);
        plot.setLegendLabelGenerator(new StandardPieSectionLabelGenerator("{0}"));
        plot.setCenterText(centerText == null ? "" : centerText);
        plot.setCenterTextMode(CenterTextMode.FIXED);
        plot.setCenterTextFont(new Font("SansSerif", Font.BOLD, 13));
        plot.setCenterTextColor(UiKit.TEXT);
        plot.setLegendItemShape(new Ellipse2D.Double(-4, -4, 8, 8));
        for (int i = 0; i < dataset.getItemCount(); i++) {
            plot.setSectionPaint(dataset.getKey(i), PALETTE[i % PALETTE.length]);
        }
        chart.getLegend().setItemFont(new Font("SansSerif", Font.PLAIN, 10));
        chart.getLegend().setBackgroundPaint(UiKit.SURFACE);
        chart.getLegend().setItemPaint(UiKit.TEXT);
        return chartPanel(chart, height);
    }

    public static JComponent horizontalBars(JsonArray rows, String labelKey, String valueKey, String axisLabel, int height) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        if (rows != null) {
            for (JsonElement element : rows) {
                if (!element.isJsonObject()) continue;
                JsonObject row = element.getAsJsonObject();
                String label = string(row, labelKey);
                double value = number(row, valueKey);
                if (!label.isBlank()) dataset.addValue(value, axisLabel, abbreviate(label, 25));
            }
        }
        if (dataset.getColumnCount() == 0) return emptyState("No product performance yet", "Completed sales will build this ranking automatically.", height);

        JFreeChart chart = ChartFactory.createBarChart(null, null, axisLabel, dataset,
                PlotOrientation.HORIZONTAL, false, true, false);
        styleCategory(chart);
        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, UiKit.PRIMARY);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.24);
        renderer.setItemMargin(0.16);
        ((NumberAxis) plot.getRangeAxis()).setNumberFormatOverride(new DecimalFormat("#,##0.##"));
        plot.getDomainAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 10));
        ChartPanel panel = chartPanel(chart, height);
        return panel;
    }

    private static void styleCategory(JFreeChart chart) {
        chart.setBackgroundPaint(UiKit.SURFACE);
        chart.setAntiAlias(true);
        chart.setTextAntiAlias(true);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(UiKit.SURFACE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(UiKit.BORDER);
        plot.setRangeGridlineStroke(new BasicStroke(1f));
        plot.setDomainGridlinesVisible(false);
        plot.getRangeAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 9));
        plot.getRangeAxis().setLabelFont(new Font("SansSerif", Font.PLAIN, 10));
        plot.getDomainAxis().setTickLabelFont(new Font("SansSerif", Font.PLAIN, 10));
        plot.getDomainAxis().setLabelFont(new Font("SansSerif", Font.PLAIN, 10));
        plot.getRangeAxis().setTickLabelPaint(UiKit.MUTED);
        plot.getDomainAxis().setTickLabelPaint(UiKit.MUTED);
    }

    private static ChartPanel chartPanel(JFreeChart chart, int height) {
        ChartPanel panel = new ChartPanel(chart);
        panel.setBackground(UiKit.SURFACE);
        panel.setBorder(new EmptyBorder(2, 2, 2, 2));
        panel.setPreferredSize(new Dimension(560, height));
        panel.setMinimumSize(new Dimension(260, Math.max(100, height - 10)));
        panel.setMinimumDrawWidth(220);
        panel.setMinimumDrawHeight(110);
        panel.setMaximumDrawWidth(1400);
        panel.setMaximumDrawHeight(900);
        return panel;
    }

    private static JComponent emptyState(String title, String detail, int height) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UiKit.SURFACE);
        panel.setPreferredSize(new Dimension(420, height));
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel("◌");
        icon.setForeground(new Color(143, 177, 158));
        icon.setFont(icon.getFont().deriveFont(Font.PLAIN, 35f));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel heading = new JLabel(title);
        heading.setForeground(UiKit.TEXT);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 12f));
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel sub = new JLabel("<html><div style='width:250px;text-align:center'>" + detail + "</div></html>");
        sub.setForeground(UiKit.MUTED);
        sub.setFont(sub.getFont().deriveFont(10f));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        copy.add(icon); copy.add(Box.createVerticalStrut(8)); copy.add(heading); copy.add(Box.createVerticalStrut(6)); copy.add(sub);
        panel.add(copy);
        return panel;
    }

    private static String formatDate(String value) {
        try {
            LocalDate date = LocalDate.parse(value);
            return date.format(DateTimeFormatter.ofPattern("dd MMM"));
        } catch (Exception ignored) {
            return value;
        }
    }

    private static String abbreviate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }

    private static double number(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return 0;
        try { return value.getAsDouble(); } catch (RuntimeException ignored) { return 0; }
    }
}
