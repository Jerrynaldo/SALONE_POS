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
import org.jfree.chart.renderer.category.BarPainter;
import org.jfree.chart.renderer.category.CategoryItemRendererState;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.data.category.CategoryDataset;
import org.jfree.chart.labels.ItemLabelAnchor;
import org.jfree.chart.labels.ItemLabelPosition;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.chart.ui.TextAnchor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.RectangularShape;
import java.text.FieldPosition;
import java.text.NumberFormat;
import java.text.ParsePosition;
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

        // Smooth line with hollow markers, compact value labels and a soft gradient fill underneath.
        final Color fillTop = withAlpha(UiKit.PRIMARY, UiKit.isDarkMode() ? 110 : 70);
        final Color fillBottom = withAlpha(UiKit.PRIMARY, 0);
        LineAndShapeRenderer line = new LineAndShapeRenderer(true, true) {
            @Override public void drawItem(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea,
                                           CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
                                           CategoryDataset data, int row, int column, int pass) {
                if (pass == 0 && column == 0) fillUnderLine(g2, dataArea, plot, domainAxis, rangeAxis, data, row);
                super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, data, row, column, pass);
            }
            private void fillUnderLine(Graphics2D g2, Rectangle2D area, CategoryPlot plot, CategoryAxis domainAxis,
                                       ValueAxis rangeAxis, CategoryDataset data, int row) {
                int count = data.getColumnCount();
                if (count < 2) return;
                RectangleEdge domainEdge = plot.getDomainAxisEdge();
                RectangleEdge rangeEdge = plot.getRangeAxisEdge();
                double baseline = rangeAxis.valueToJava2D(Math.max(0, rangeAxis.getLowerBound()), area, rangeEdge);
                Path2D.Double shape = new Path2D.Double();
                double firstX = 0, lastX = 0;
                boolean started = false;
                for (int c = 0; c < count; c++) {
                    Number value = data.getValue(row, c);
                    if (value == null) continue;
                    double x = domainAxis.getCategoryMiddle(c, count, area, domainEdge);
                    double y = rangeAxis.valueToJava2D(value.doubleValue(), area, rangeEdge);
                    if (!started) { shape.moveTo(x, baseline); shape.lineTo(x, y); firstX = x; started = true; }
                    else shape.lineTo(x, y);
                    lastX = x;
                }
                if (!started) return;
                shape.lineTo(lastX, baseline);
                shape.lineTo(firstX, baseline);
                shape.closePath();
                Paint previous = g2.getPaint();
                g2.setPaint(new GradientPaint(0f, (float) area.getMinY(), fillTop, 0f, (float) baseline, fillBottom));
                g2.fill(shape);
                g2.setPaint(previous);
            }
        };
        line.setSeriesPaint(0, UiKit.PRIMARY);
        line.setSeriesStroke(0, new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line.setSeriesShapesVisible(0, true);
        line.setSeriesShape(0, new Ellipse2D.Double(-4, -4, 8, 8));
        line.setUseFillPaint(true);
        line.setSeriesFillPaint(0, UiKit.SURFACE);
        line.setUseOutlinePaint(true);
        line.setSeriesOutlinePaint(0, UiKit.PRIMARY);
        line.setSeriesOutlineStroke(0, new BasicStroke(2.2f));
        line.setDefaultItemLabelsVisible(true);
        line.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new CompactNumberFormat()));
        line.setDefaultItemLabelFont(font(Font.BOLD, 10f));
        line.setDefaultItemLabelPaint(UiKit.TEXT);
        line.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE12, TextAnchor.BOTTOM_CENTER));
        plot.setRenderer(line);

        NumberAxis range = (NumberAxis) plot.getRangeAxis();
        range.setNumberFormatOverride(new CompactNumberFormat());
        range.setUpperMargin(0.22);
        CategoryAxis axis = plot.getDomainAxis();
        axis.setLowerMargin(0.04);
        axis.setUpperMargin(0.04);
        // On narrow windows "28 Nov" wraps onto two lines instead of collapsing to "…".
        axis.setMaximumCategoryLabelLines(2);
        axis.setMaximumCategoryLabelWidthRatio(1.0f);
        return chartPanel(chart, height);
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
        chart.setAntiAlias(true);
        chart.setTextAntiAlias(true);
        RingPlot plot = (RingPlot) chart.getPlot();
        plot.setBackgroundPaint(UiKit.SURFACE);
        plot.setOutlineVisible(false);
        plot.setInteriorGap(0.03);
        plot.setSectionDepth(0.30);
        // A surface-coloured gap between slices reads as clean, separated segments.
        plot.setSeparatorsVisible(true);
        plot.setSeparatorPaint(UiKit.SURFACE);
        plot.setSeparatorStroke(new BasicStroke(3f));
        plot.setSectionOutlinesVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelGenerator(null);
        plot.setLegendLabelGenerator(new StandardPieSectionLabelGenerator("{0}  ·  {1}", new DecimalFormat("#,##0"), new DecimalFormat("0%")));
        plot.setCenterText(centerText == null ? "" : centerText);
        plot.setCenterTextMode(CenterTextMode.FIXED);
        plot.setCenterTextFont(font(Font.BOLD, 12f));
        plot.setCenterTextColor(UiKit.MUTED);
        plot.setLegendItemShape(new Ellipse2D.Double(-4, -4, 8, 8));
        for (int i = 0; i < dataset.getItemCount(); i++) {
            plot.setSectionPaint(dataset.getKey(i), i == 0 ? UiKit.PRIMARY : PALETTE[i % PALETTE.length]);
        }
        // Legend beside the ring uses the card's wide shape better than a legend underneath.
        chart.getLegend().setPosition(RectangleEdge.RIGHT);
        chart.getLegend().setItemFont(font(Font.PLAIN, 10.5f));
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
        final int count = dataset.getColumnCount();
        // The top seller gets the strongest colour and the shade softens down the ranking.
        BarRenderer renderer = new BarRenderer() {
            @Override public Paint getItemPaint(int row, int column) {
                float fade = count <= 1 ? 0f : (UiKit.isDarkMode() ? 0.38f : 0.55f) * column / (count - 1);
                return blend(UiKit.PRIMARY, UiKit.SURFACE, fade);
            }
        };
        renderer.setBarPainter(new RoundedBarPainter());
        renderer.setShadowVisible(false);
        renderer.setMaximumBarWidth(0.45);
        renderer.setItemMargin(0.1);
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}", new CompactNumberFormat()));
        renderer.setDefaultItemLabelFont(font(Font.BOLD, 10f));
        renderer.setDefaultItemLabelPaint(UiKit.TEXT);
        renderer.setDefaultPositiveItemLabelPosition(new ItemLabelPosition(ItemLabelAnchor.OUTSIDE3, TextAnchor.CENTER_LEFT));
        plot.setRenderer(renderer);
        NumberAxis range = (NumberAxis) plot.getRangeAxis();
        range.setNumberFormatOverride(new CompactNumberFormat());
        range.setUpperMargin(0.18);
        // Every bar carries its own value label, so the numeric axis and gridlines are redundant clutter.
        range.setVisible(false);
        plot.setRangeGridlinesVisible(false);
        CategoryAxis domain = plot.getDomainAxis();
        domain.setTickLabelFont(font(Font.PLAIN, 10f));
        domain.setTickLabelPaint(UiKit.TEXT);
        domain.setMaximumCategoryLabelWidthRatio(0.5f);
        return chartPanel(chart, height);
    }

    private static void styleCategory(JFreeChart chart) {
        chart.setBackgroundPaint(UiKit.SURFACE);
        chart.setAntiAlias(true);
        chart.setTextAntiAlias(true);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(UiKit.SURFACE);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(UiKit.BORDER);
        plot.setRangeGridlineStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{2f, 4f}, 0f));
        plot.setDomainGridlinesVisible(false);
        plot.setInsets(new org.jfree.chart.ui.RectangleInsets(4, 2, 2, 8));
        for (org.jfree.chart.axis.Axis axis : new org.jfree.chart.axis.Axis[]{plot.getRangeAxis(), plot.getDomainAxis()}) {
            axis.setAxisLineVisible(false);
            axis.setTickMarksVisible(false);
            axis.setTickLabelFont(font(Font.PLAIN, 9.5f));
            axis.setLabelFont(font(Font.PLAIN, 10f));
            axis.setTickLabelPaint(UiKit.MUTED);
            axis.setLabelPaint(UiKit.MUTED);
        }
    }

    private static ChartPanel chartPanel(JFreeChart chart, int height) {
        ChartPanel panel = new ChartPanel(chart);
        panel.setBackground(UiKit.SURFACE);
        panel.setBorder(new EmptyBorder(0, 0, 0, 0));
        // Small baseline so the dashboard grid can size the chart to its card; drawing is scaled to fit.
        panel.setPreferredSize(new Dimension(200, height));
        panel.setMinimumDrawWidth(200);
        panel.setMinimumDrawHeight(90);
        panel.setMaximumDrawWidth(1800);
        panel.setMaximumDrawHeight(1200);
        // Dragging on a summary chart should not zoom it into an unreadable state.
        panel.setDomainZoomable(false);
        panel.setRangeZoomable(false);
        return panel;
    }

    private static Font font(int style, float size) {
        Font base = UIManager.getFont("Label.font");
        String family = base != null ? base.getFamily() : Font.SANS_SERIF;
        return new Font(family, style, 1).deriveFont(style, size);
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static Color blend(Color from, Color to, float amount) {
        float a = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(from.getRed() + (to.getRed() - from.getRed()) * a),
                Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * a),
                Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * a));
    }

    /** Pill-shaped bars. */
    private static final class RoundedBarPainter implements BarPainter {
        @Override public void paintBar(Graphics2D g2, BarRenderer renderer, int row, int column,
                                       RectangularShape bar, RectangleEdge base) {
            double arc = Math.min(10, Math.min(bar.getWidth(), bar.getHeight()));
            g2.setPaint(renderer.getItemPaint(row, column));
            g2.fill(new RoundRectangle2D.Double(bar.getX(), bar.getY(), bar.getWidth(), bar.getHeight(), arc, arc));
        }
        @Override public void paintBarShadow(Graphics2D g2, BarRenderer renderer, int row, int column,
                                             RectangularShape bar, RectangleEdge base, boolean pegShadow) { }
    }

    /** 1,250 → 1.3K, 2,400,000 → 2.4M. Keeps axis ticks and data labels short. */
    private static final class CompactNumberFormat extends NumberFormat {
        private final DecimalFormat plain = new DecimalFormat("#,##0.##");
        private final DecimalFormat compact = new DecimalFormat("#,##0.#");
        @Override public StringBuffer format(double value, StringBuffer out, FieldPosition pos) {
            double abs = Math.abs(value);
            if (abs >= 1_000_000) return out.append(compact.format(value / 1_000_000)).append('M');
            if (abs >= 10_000) return out.append(compact.format(value / 1_000)).append('K');
            return out.append(plain.format(value));
        }
        @Override public StringBuffer format(long value, StringBuffer out, FieldPosition pos) { return format((double) value, out, pos); }
        @Override public Number parse(String source, ParsePosition pos) { return plain.parse(source, pos); }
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
