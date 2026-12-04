package com.salonepos.views.pages;

import com.salonepos.components.*;
import com.salonepos.services.SupabaseClient;
import com.google.gson.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public final class SalesHistoryPanel extends BasePanel {
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"RECEIPT", "DATE", "TOTAL", "PAYMENT METHOD", "STATUS"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final SupabaseClient client;
    public SalesHistoryPanel(com.salonepos.models.AppUser user, SupabaseClient client) {
        this.client = client;
        add(pageHeading("Sales history", "Review completed transactions and look up previous receipts."), BorderLayout.NORTH);
        JTable table = new JTable(model); table.setAutoCreateRowSorter(true); UiKit.styleTable(table);
        JButton refresh = UiKit.secondaryButton("↻  Refresh");
        JPanel card = UiKit.card(new BorderLayout(12, 14));
        JPanel toolbar = UiKit.transparent(new BorderLayout()); toolbar.add(UiKit.eyebrow("TRANSACTION REGISTER"), BorderLayout.WEST); toolbar.add(refresh, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH); card.add(UiKit.scroll(table), BorderLayout.CENTER); add(card, BorderLayout.CENTER);
        refresh.addActionListener(e -> load()); load();
    }
    private void load() {
        refreshInBackground();
    }
    private void refreshInBackground() {
        new SwingWorker<JsonElement, Void>() {
            protected JsonElement doInBackground() { return client.get("sales", "select=receipt_number,created_at,total_amount,payment_method,status&order=created_at.desc&limit=200"); }
            protected void done() {
                try { model.setRowCount(0); JsonElement data = get(); for (JsonElement x : data.getAsJsonArray()) { JsonObject o = x.getAsJsonObject(); model.addRow(new Object[]{s(o,"receipt_number"), s(o,"created_at"), s(o,"total_amount"), s(o,"payment_method"), s(o,"status")}); } }
                catch (Exception ex) { JOptionPane.showMessageDialog(SalesHistoryPanel.this, ex.getMessage(), "Sales history", JOptionPane.ERROR_MESSAGE); }
            }
        }.execute();
    }
    private static String s(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }
    public String pageTitle() { return "Sales History"; }
}
