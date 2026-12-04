package com.salonepos.views.pages;

import com.salonepos.components.BasePanel;
import com.salonepos.components.UiKit;
import com.salonepos.models.AppUser;
import com.salonepos.models.ManagedUser;
import com.salonepos.models.UserRole;
import com.salonepos.services.SupabaseClient;
import com.salonepos.services.UserManagementService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UserManagementPanel extends BasePanel {
    private static final String[] COLUMNS = {"STAFF MEMBER", "EMAIL ADDRESS", "ROLE", "ACCOUNT STATUS", "CREATED"};
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private final AppUser currentUser;
    private final UserManagementService service;
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel countLabel = new JLabel("Loading staff…");
    private final JTextField searchField = new JTextField(20);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private List<ManagedUser> users = new ArrayList<>();
    private JButton toggleButton;

    public UserManagementPanel(AppUser user, SupabaseClient client) {
        currentUser = user;
        service = new UserManagementService(client);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        if (user.role() != UserRole.ADMIN) {
            JOptionPane.showMessageDialog(this, "Only administrators can manage staff accounts.", "Access denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        refreshUsers();
    }

    @Override public String pageTitle() { return "User Management"; }

    private JPanel buildHeader() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(heading("User management"));
        JLabel subtitle = new JLabel("Create staff accounts, assign access roles and manage account status.");
        subtitle.setForeground(UiKit.MUTED);
        subtitle.setBorder(new EmptyBorder(5, 0, 0, 0));
        titles.add(subtitle);
        panel.add(titles, BorderLayout.WEST);
        JButton add = new JButton("+  Add staff member");
        add.setFont(add.getFont().deriveFont(Font.BOLD, 13f));
        add.setBackground(UiKit.PRIMARY);
        add.setForeground(Color.WHITE);
        add.setFocusPainted(false);
        add.setBorder(new EmptyBorder(11, 16, 11, 16));
        add.addActionListener(e -> showCreateDialog());
        panel.add(add, BorderLayout.EAST);
        return panel;
    }

    private JPanel buildContent() {
        JPanel wrapper = new JPanel(new BorderLayout(12, 12));
        wrapper.setOpaque(false);
        JPanel toolbar = new JPanel(new BorderLayout(10, 10));
        toolbar.setOpaque(false);
        searchField.setToolTipText("Search by name, email or role");
        searchField.putClientProperty("JTextField.placeholderText", "Search staff…");
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void changed() {
                String q = searchField.getText().trim();
                sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { changed(); }
        });
        toolbar.add(searchField, BorderLayout.WEST);
        countLabel.setForeground(UiKit.MUTED);
        toolbar.add(countLabel, BorderLayout.EAST);
        wrapper.add(toolbar, BorderLayout.NORTH);

        table.setRowSorter(sorter);
        UiKit.styleTable(table);
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiKit.BORDER));
        wrapper.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton refresh = new JButton("Refresh list");
        refresh.addActionListener(e -> refreshUsers());
        JButton role = new JButton("Change role");
        role.addActionListener(e -> changeRole());
        toggleButton = new JButton("Disable account");
        toggleButton.addActionListener(e -> toggleSelectedAccount());
        table.getSelectionModel().addListSelectionListener(e -> updateSelectionActions());
        actions.add(refresh); actions.add(role); actions.add(toggleButton);
        wrapper.add(actions, BorderLayout.SOUTH);
        return wrapper;
    }

    private void refreshUsers() {
        setBusy(true);
        SwingWorker<List<ManagedUser>, Void> worker = new SwingWorker<>() {
            @Override protected List<ManagedUser> doInBackground() { return service.listUsers(); }
            @Override protected void done() {
                setBusy(false);
                try {
                    users = get();
                    model.setRowCount(0);
                    for (ManagedUser u : users) model.addRow(new Object[]{u.fullName(), u.email(), u.role().name(), u.active() ? "ACTIVE" : "DISABLED", formatDate(u.createdAt())});
                    countLabel.setText(users.size() + (users.size() == 1 ? " staff account" : " staff accounts"));
                    updateSelectionActions();
                } catch (Exception ex) { showError("Could not load staff accounts", rootMessage(ex)); }
            }
        };
        worker.execute();
    }

    private void showCreateDialog() {
        JTextField name = new JTextField(24);
        JTextField email = new JTextField(24);
        JPasswordField password = new JPasswordField(24);
        JComboBox<UserRole> role = new JComboBox<>(UserRole.values());
        role.setSelectedItem(UserRole.CASHIER);
        JButton generate = new JButton("Generate");
        generate.addActionListener(e -> password.setText(generatePassword()));
        JPanel passwordRow = new JPanel(new BorderLayout(6, 0));
        passwordRow.add(password, BorderLayout.CENTER); passwordRow.add(generate, BorderLayout.EAST);
        JLabel hint = new JLabel("Use a unique initial password with at least 10 characters.");
        hint.setForeground(UiKit.MUTED);
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 4); c.anchor = GridBagConstraints.WEST; c.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(form, c, 0, "Full name", name);
        addFormRow(form, c, 1, "Email address", email);
        addFormRow(form, c, 2, "Initial password", passwordRow);
        addFormRow(form, c, 3, "Access role", role);
        c.gridx = 1; c.gridy = 4; form.add(hint, c);
        int choice = JOptionPane.showConfirmDialog(this, form, "Create staff account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        String fullName = name.getText().trim();
        String emailValue = email.getText().trim();
        String passwordValue = new String(password.getPassword());
        UserRole roleValue = (UserRole) role.getSelectedItem();
        if (fullName.length() < 2 || fullName.length() > 100) { showError("Invalid name", "Enter a name between 2 and 100 characters."); return; }
        if (!emailValue.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) { showError("Invalid email", "Enter a valid email address."); return; }
        if (passwordValue.length() < 10) { showError("Weak initial password", "Use an initial password with at least 10 characters."); return; }
        if (roleValue == null) { showError("Missing role", "Choose an access role."); return; }

        setBusy(true);
        SwingWorker<ManagedUser, Void> worker = new SwingWorker<>() {
            @Override protected ManagedUser doInBackground() { return service.createUser(fullName, emailValue, passwordValue, roleValue); }
            @Override protected void done() {
                setBusy(false);
                try {
                    ManagedUser created = get();
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            "Account created for " + created.fullName() + ".\nRole: " + created.role() + "\n\nShare the initial password with the staff member through a private channel. Do not send it in a public group.",
                            "Staff account created", JOptionPane.INFORMATION_MESSAGE);
                    refreshUsers();
                } catch (Exception ex) { showError("Could not create staff account", rootMessage(ex)); }
            }
        };
        worker.execute();
    }

    private void changeRole() {
        ManagedUser selected = selectedUser();
        if (selected == null) { showError("Select a staff member", "Choose a staff account from the table first."); return; }
        if (selected.id().equals(currentUser.id())) { showError("Protected account", "You cannot change your own administrator role here."); return; }
        JComboBox<UserRole> roles = new JComboBox<>(UserRole.values());
        roles.setSelectedItem(selected.role());
        int choice = JOptionPane.showConfirmDialog(this, roles, "Change role for " + selected.fullName(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;
        UserRole newRole = (UserRole) roles.getSelectedItem();
        if (newRole == null || newRole == selected.role()) return;
        runAction("Role updated", () -> service.setRole(selected.id(), newRole));
    }

    private void toggleSelectedAccount() {
        ManagedUser selected = selectedUser();
        if (selected == null) { showError("Select a staff member", "Choose a staff account from the table first."); return; }
        if (selected.id().equals(currentUser.id())) { showError("Protected account", "You cannot disable your own account."); return; }
        boolean next = !selected.active();
        String verb = next ? "re-enable" : "disable";
        int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to " + verb + " " + selected.fullName() + "?",
                "Confirm account change", JOptionPane.YES_NO_OPTION, next ? JOptionPane.QUESTION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) runAction("Account status updated", () -> service.setActive(selected.id(), next));
    }

    private void runAction(String success, Runnable action) {
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override protected Void doInBackground() { action.run(); return null; }
            @Override protected void done() {
                setBusy(false);
                try { get(); JOptionPane.showMessageDialog(UserManagementPanel.this, success + ".", "User management", JOptionPane.INFORMATION_MESSAGE); refreshUsers(); }
                catch (Exception ex) { showError("User management action failed", rootMessage(ex)); }
            }
        };
        worker.execute();
    }

    private ManagedUser selectedUser() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = table.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= users.size()) return null;
        return users.get(modelRow);
    }

    private void updateSelectionActions() {
        ManagedUser u = selectedUser();
        if (toggleButton != null) toggleButton.setText(u != null && !u.active() ? "Re-enable account" : "Disable account");
    }
    private void setBusy(boolean busy) {
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (toggleButton != null) toggleButton.setEnabled(!busy);
    }
    private void showError(String title, String message) { JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE); }
    private static String rootMessage(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) t = t.getCause();
        String message = t.getMessage();
        if (message == null || message.isBlank()) message = ex.getMessage();
        return message == null || message.isBlank() ? "An unexpected error occurred." : message;
    }
    private static String formatDate(String value) {
        try { return DATE_FORMAT.withZone(ZoneId.systemDefault()).format(Instant.parse(value)); }
        catch (Exception ignored) { return value == null || value.isBlank() ? "—" : value; }
    }
    private static String generatePassword() {
        final String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
        SecureRandom random = new SecureRandom();
        StringBuilder result = new StringBuilder(16);
        for (int i = 0; i < 16; i++) result.append(chars.charAt(random.nextInt(chars.length())));
        return result.toString();
    }
    private static void addFormRow(JPanel panel, GridBagConstraints c, int row, String label, Component field) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; panel.add(new JLabel(label + ":"), c);
        c.gridx = 1; c.weightx = 1; panel.add(field, c);
    }
}
