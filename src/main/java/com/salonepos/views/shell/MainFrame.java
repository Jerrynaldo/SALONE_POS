package com.salonepos.views.shell;

import com.salonepos.components.*;
import com.salonepos.config.AppConfig;
import com.salonepos.models.*;
import com.salonepos.security.SessionManager;
import com.salonepos.services.*;
import com.salonepos.views.auth.LoginFrame;
import com.salonepos.views.pages.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MainFrame extends JFrame {
    private final SupabaseClient client;
    private final SessionManager session;
    private final AppConfig config;
    private final AppUser user;
    private final JPanel pageHost = new JPanel(new BorderLayout());
    private final Map<String, JButton> navigation = new LinkedHashMap<>();
    private JLabel workspaceTitle;

    public MainFrame(SupabaseClient client, SessionManager session, AppConfig config) {
        this(client, session, config, "Dashboard");
    }

    private MainFrame(SupabaseClient client, SessionManager session, AppConfig config, String initialPage) {
        super("SALONE-POS | Business workspace");
        this.client = client;
        this.session = session;
        this.config = config;
        this.user = session.user().orElseThrow();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setMinimumSize(new Dimension(Math.min(1000, screen.width - 40), Math.min(640, screen.height - 80)));
        setSize(Math.min(1440, screen.width - 40), Math.min(900, screen.height - 80));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiKit.CANVAS);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildWorkspace(), BorderLayout.CENTER);
        setContentPane(root);
        showPage(initialPage);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 16));
        sidebar.setBackground(UiKit.SURFACE);
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, UiKit.BORDER), new EmptyBorder(20, 14, 14, 14)));

        JPanel top = UiKit.transparent();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel brand = UiKit.transparent(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.add(new BrandMark(40));
        JPanel brandText = UiKit.transparent();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("SALONE");
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        name.setForeground(UiKit.PRIMARY_DARK);
        JLabel product = new JLabel("POINT OF SALE");
        product.setFont(product.getFont().deriveFont(Font.BOLD, 8.5f));
        product.setForeground(UiKit.MUTED);
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(product);
        brand.add(brandText);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(brand);
        top.add(Box.createVerticalStrut(24));

        addSection(top, "WORKSPACE", new String[]{"Dashboard", "Products", "Point of Sale", "Inventory", "Sales History"});
        if (user.role() != UserRole.CASHIER) addSection(top, "INSIGHTS", new String[]{"Reports"});
        if (user.role() == UserRole.ADMIN) addSection(top, "ADMINISTRATION", new String[]{"User Management"});
        sidebar.add(top, BorderLayout.NORTH);

        JPanel bottom = UiKit.transparent();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JPanel profile = new JPanel(new BorderLayout(10, 4));
        profile.setBackground(UiKit.SURFACE_ALT);
        profile.setBorder(new EmptyBorder(10, 9, 10, 9));
        JLabel avatar = new JLabel(initials(user.fullName()), SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(UiKit.PRIMARY_SOFT);
        avatar.setForeground(UiKit.PRIMARY_DARK);
        avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, 12f));
        avatar.setPreferredSize(new Dimension(36, 36));
        JPanel details = UiKit.transparent();
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        JLabel fullName = new JLabel(user.fullName());
        fullName.setFont(fullName.getFont().deriveFont(Font.BOLD, 11.5f));
        fullName.setForeground(UiKit.TEXT);
        JLabel role = new JLabel(user.role().name());
        role.setFont(role.getFont().deriveFont(Font.BOLD, 9f));
        role.setForeground(UiKit.SUCCESS);
        details.add(fullName);
        details.add(Box.createVerticalStrut(4));
        details.add(role);
        profile.add(avatar, BorderLayout.WEST);
        profile.add(details, BorderLayout.CENTER);
        bottom.add(profile);
        bottom.add(Box.createVerticalStrut(9));
        JButton signOut = UiKit.secondaryButton("↗   Sign out");
        signOut.setHorizontalAlignment(SwingConstants.LEFT);
        signOut.setAlignmentX(Component.LEFT_ALIGNMENT);
        signOut.addActionListener(e -> logout());
        bottom.add(signOut);
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addSection(JPanel parent, String title, String[] items) {
        JLabel label = UiKit.eyebrow(title);
        label.setBorder(new EmptyBorder(0, 8, 7, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(label);
        for (String item : items) {
            JButton button = new JButton(navMark(item) + "   " + item);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFont(button.getFont().deriveFont(Font.PLAIN, 12f));
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(9, 10, 9, 10));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setBackground(UiKit.SURFACE);
            button.setForeground(UiKit.TEXT);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.addActionListener(e -> showPage(item));
            navigation.put(item, button);
            parent.add(button);
            parent.add(Box.createVerticalStrut(2));
        }
        parent.add(Box.createVerticalStrut(14));
    }

    private JPanel buildWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(UiKit.CANVAS);
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(UiKit.SURFACE);
        topbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.BORDER), new EmptyBorder(12, 18, 12, 18)));

        JPanel titleBlock = UiKit.transparent();
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        workspaceTitle = new JLabel("Dashboard");
        workspaceTitle.setFont(workspaceTitle.getFont().deriveFont(Font.BOLD, 15f));
        workspaceTitle.setForeground(UiKit.TEXT);
        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")));
        date.setFont(date.getFont().deriveFont(10f));
        date.setForeground(UiKit.MUTED);
        titleBlock.add(workspaceTitle);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(date);
        topbar.add(titleBlock, BorderLayout.WEST);

        JPanel rightActions = UiKit.transparent(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        JButton theme = UiKit.secondaryButton(UiKit.isDarkMode() ? "☀  Light mode" : "☾  Dark mode");
        theme.setToolTipText("Switch the workspace appearance");
        theme.addActionListener(e -> switchTheme());
        JLabel secure = new JLabel("●  SECURE WORKSPACE");
        secure.setFont(secure.getFont().deriveFont(Font.BOLD, 9f));
        secure.setForeground(UiKit.SUCCESS);
        rightActions.add(theme);
        rightActions.add(secure);
        topbar.add(rightActions, BorderLayout.EAST);
        workspace.add(topbar, BorderLayout.NORTH);

        pageHost.setBackground(UiKit.CANVAS);
        pageHost.setBorder(BorderFactory.createEmptyBorder());
        workspace.add(pageHost, BorderLayout.CENTER);
        return workspace;
    }

    private void switchTheme() {
        String currentPage = workspaceTitle.getText();
        Dimension currentSize = getSize();
        Point currentLocation = getLocation();
        UiKit.toggleTheme();
        dispose();
        MainFrame replacement = new MainFrame(client, session, config, currentPage);
        replacement.setSize(currentSize);
        replacement.setLocation(currentLocation);
        replacement.setVisible(true);
    }

    private void showPage(String name) {
        navigation.forEach((key, button) -> {
            boolean selected = key.equals(name);
            button.setBackground(selected ? UiKit.PRIMARY : UiKit.SURFACE);
            button.setForeground(selected ? Color.WHITE : UiKit.TEXT);
            button.setFont(button.getFont().deriveFont(selected ? Font.BOLD : Font.PLAIN, 12f));
        });
        workspaceTitle.setText(name);
        JComponent panel = switch (name) {
            case "Dashboard" -> new DashboardPanel(user, client, config);
            case "Products" -> new ProductsPanel(user, client, config);
            case "Point of Sale" -> new PosPanel(user, client, config);
            case "Inventory" -> new InventoryPanel(user, client);
            case "Sales History" -> new SalesHistoryPanel(user, client);
            case "Reports" -> new ReportsPanel(user, client, config);
            case "User Management" -> new UserManagementPanel(user, client);
            default -> new DashboardPanel(user, client, config);
        };
        pageHost.removeAll();
        FadePanel animatedPage = new FadePanel();
        animatedPage.add(panel, BorderLayout.CENTER);
        pageHost.add(animatedPage, BorderLayout.CENTER);
        animatedPage.animateIn();
        pageHost.revalidate();
        pageHost.repaint();
        setTitle("SALONE-POS | " + name);
    }

    private String navMark(String name) {
        return switch (name) {
            case "Dashboard" -> "▦";
            case "Products" -> "◇";
            case "Point of Sale" -> "▣";
            case "Inventory" -> "▤";
            case "Sales History" -> "◷";
            case "Reports" -> "▥";
            default -> "♙";
        };
    }

    private String initials(String name) {
        if (name == null || name.isBlank()) return "SP";
        String[] parts = name.trim().split("\\s+");
        return parts.length == 1 ? parts[0].substring(0, 1).toUpperCase()
                : (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "Sign out of SALONE-POS?", "Confirm sign out", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            try { new AuthService(client, session).logout(); } catch (Exception ignored) { }
            dispose();
            new LoginFrame(client, session, config).setVisible(true);
        }
    }
}
