package com.salonepos.views.auth;

import com.salonepos.components.BrandMark;
import com.salonepos.components.FadePanel;
import com.salonepos.components.UiKit;
import com.salonepos.config.AppConfig;
import com.salonepos.models.AppUser;
import com.salonepos.security.SessionManager;
import com.salonepos.services.AuthService;
import com.salonepos.services.SupabaseClient;
import com.salonepos.views.shell.MainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class LoginFrame extends JFrame {
    private final SupabaseClient client;
    private final SessionManager session;
    private final AppConfig config;
    private final JTextField email = new JTextField(24);
    private final JPasswordField password = new JPasswordField(24);
    private final JButton login = UiKit.primaryButton("Sign in to workspace  →");
    private final JLabel status = new JLabel(" ");

    public LoginFrame(SupabaseClient client, SessionManager session, AppConfig config) {
        super("SALONE-POS | Sign in"); this.client = client; this.session = session; this.config = config;
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1060, 690); setMinimumSize(new Dimension(900, 620)); setLocationRelativeTo(null);
        FadePanel root = new FadePanel(); root.setLayout(new GridLayout(1, 2, 0, 0)); root.setBackground(Color.WHITE);
        login.setBackground(UiKit.LOGIN_PRIMARY);
        login.setForeground(Color.WHITE);
        email.setBackground(Color.WHITE); email.setForeground(UiKit.LOGIN_TEXT); email.setCaretColor(UiKit.LOGIN_TEXT);
        password.setBackground(Color.WHITE); password.setForeground(UiKit.LOGIN_TEXT); password.setCaretColor(UiKit.LOGIN_TEXT);
        root.add(buildBrandStory()); root.add(buildForm()); setContentPane(root); root.animateIn();
        login.addActionListener(e -> authenticate()); password.addActionListener(e -> authenticate());
        if (!client.isConfigured()) {
            login.setEnabled(false);
            JOptionPane.showMessageDialog(this, "Configure SUPABASE_URL and SUPABASE_ANON_KEY before signing in.", "Configuration required", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private JPanel buildBrandStory() {
        JPanel panel = new BrandStoryPanel(); panel.setLayout(new BorderLayout()); panel.setBackground(UiKit.PRIMARY_DARK); panel.setBorder(new EmptyBorder(34, 42, 34, 42));
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0)); brand.setOpaque(false);
        brand.add(new BrandMark(48));
        JPanel lockup = new JPanel(); lockup.setOpaque(false); lockup.setLayout(new BoxLayout(lockup, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("SALONE-POS"); name.setForeground(Color.WHITE); name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        JLabel tagline = new JLabel("BUSINESS MANAGEMENT SUITE"); tagline.setForeground(new Color(194, 218, 204)); tagline.setFont(tagline.getFont().deriveFont(Font.BOLD, 8.5f));
        lockup.add(name); lockup.add(Box.createVerticalStrut(4)); lockup.add(tagline); brand.add(lockup); panel.add(brand, BorderLayout.NORTH);

        JPanel message = new JPanel(); message.setOpaque(false); message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("MADE FOR MODERN RETAIL"); eyebrow.setForeground(new Color(153, 205, 174)); eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD, 10f));
        JLabel headline = new JLabel("<html>Your business.<br>In better order.</html>"); headline.setForeground(Color.WHITE); headline.setFont(headline.getFont().deriveFont(Font.BOLD, 36f));
        JLabel body = new JLabel("<html><div style='width:340px;line-height:1.6'>Bring sales, inventory, staff and business insights together in one calm, beautifully organised workspace.</div></html>");
        body.setForeground(new Color(211, 225, 217)); body.setFont(body.getFont().deriveFont(13f));
        message.add(eyebrow); message.add(Box.createVerticalStrut(20)); message.add(headline); message.add(Box.createVerticalStrut(18)); message.add(body);
        panel.add(message, BorderLayout.CENTER);
        JLabel footer = new JLabel("SIERRA LEONE  ·  RETAIL OPERATIONS"); footer.setForeground(new Color(174, 202, 185)); footer.setFont(footer.getFont().deriveFont(Font.BOLD, 9f)); panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildForm() {
        JPanel outer = new JPanel(new GridBagLayout()); outer.setBackground(Color.WHITE); outer.setBorder(new EmptyBorder(36, 52, 36, 52));
        JPanel form = new JPanel(); form.setOpaque(false); form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS)); form.setMaximumSize(new Dimension(390, 460));
        JLabel welcome = new JLabel("Welcome back"); welcome.setForeground(UiKit.LOGIN_TEXT); welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 29f)); welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel instruction = new JLabel("Sign in with your staff account to continue."); instruction.setForeground(UiKit.LOGIN_MUTED); instruction.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(welcome); form.add(Box.createVerticalStrut(9)); form.add(instruction); form.add(Box.createVerticalStrut(38));
        addField(form, "EMAIL ADDRESS", email);
        addField(form, "PASSWORD", password);
        JPanel options = new JPanel(new BorderLayout()); options.setOpaque(false); options.setMaximumSize(new Dimension(390, 28));
        JCheckBox show = new JCheckBox("Show password"); show.setOpaque(false); show.setForeground(UiKit.LOGIN_MUTED); show.setFont(show.getFont().deriveFont(10.5f));
        show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : '•'));
        options.add(show, BorderLayout.WEST); form.add(options); form.add(Box.createVerticalStrut(22));
        login.setAlignmentX(Component.LEFT_ALIGNMENT); login.setMaximumSize(new Dimension(390, 48)); login.setPreferredSize(new Dimension(390, 48));
        form.add(login); form.add(Box.createVerticalStrut(13));
        status.setForeground(UiKit.LOGIN_MUTED); status.setFont(status.getFont().deriveFont(10.5f)); status.setAlignmentX(Component.LEFT_ALIGNMENT); form.add(status);
        form.add(Box.createVerticalStrut(28));
        JLabel security = new JLabel("⌑  Protected staff access  ·  Session secured"); security.setForeground(UiKit.LOGIN_MUTED); security.setFont(security.getFont().deriveFont(10f)); security.setAlignmentX(Component.LEFT_ALIGNMENT); form.add(security);
        outer.add(form); return outer;
    }

    private void addField(JPanel parent, String labelText, JComponent field) {
        JLabel label = new JLabel(labelText); label.setForeground(UiKit.LOGIN_TEXT); label.setFont(label.getFont().deriveFont(Font.BOLD, 10f)); label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(390, 46)); field.setPreferredSize(new Dimension(390, 46));
        field.setFont(field.getFont().deriveFont(13f)); field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiKit.LOGIN_BORDER, 1, true), new EmptyBorder(10, 12, 10, 12)));
        if (field == email) email.putClientProperty("JTextField.placeholderText", "name@business.com");
        if (field == password) password.putClientProperty("JTextField.placeholderText", "Enter your password");
        parent.add(label); parent.add(Box.createVerticalStrut(8)); parent.add(field); parent.add(Box.createVerticalStrut(20));
    }

    private static final class BrandStoryPanel extends JPanel {
        private double phase;
        private final Timer bubbleTimer = new Timer(40, event -> {
            phase += 0.025;
            repaint();
        });

        @Override public void addNotify() {
            super.addNotify();
            if (!bubbleTimer.isRunning()) bubbleTimer.start();
        }

        @Override public void removeNotify() {
            bubbleTimer.stop();
            super.removeNotify();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(5, 61, 43), getWidth(), getHeight(), new Color(12, 91, 62)));
            g.fillRect(0, 0, getWidth(), getHeight());

            // Only the existing decorative bubbles move; all login copy and controls remain still.
            double p = phase;
            int firstX = getWidth() - 220 + (int) (Math.sin(p) * 28);
            int firstY = getHeight() - 240 + (int) (Math.cos(p * 0.72) * 22);
            int secondX = getWidth() - 115 + (int) (Math.sin(p * 0.83 + 1.2) * 18);
            int secondY = getHeight() - 135 + (int) (Math.cos(p * 0.91 + 0.6) * 16);
            int ringX = getWidth() - 260 + (int) (Math.sin(p * 0.55 + 0.4) * 22);
            int ringY = getHeight() - 280 + (int) (Math.cos(p * 0.61 + 0.7) * 18);

            g.setColor(new Color(255, 255, 255, 13));
            g.fillOval(firstX, firstY, 360, 360);
            g.fillOval(secondX, secondY, 150, 150);
            g.setColor(new Color(255, 255, 255, 22));
            g.setStroke(new BasicStroke(1.2f));
            g.drawOval(ringX, ringY, 420, 420);
            g.dispose();
        }
    }

    private void authenticate() {
        String em = email.getText().trim(); String pw = new String(password.getPassword());
        if (em.isBlank() || pw.isBlank()) { status.setForeground(new Color(195, 75, 75)); status.setText("Enter your email address and password."); return; }
        login.setEnabled(false); login.setText("Signing in…"); status.setForeground(UiKit.LOGIN_MUTED); status.setText("Securely verifying your account…");
        SwingWorker<AppUser, Void> worker = new SwingWorker<>() {
            @Override protected AppUser doInBackground() { return new AuthService(client, session).login(em, pw); }
            @Override protected void done() {
                login.setEnabled(true); login.setText("Sign in to workspace  →");
                try { get(); dispose(); new MainFrame(client, session, config).setVisible(true); }
                catch (Exception ex) { Throwable cause = ex.getCause() == null ? ex : ex.getCause(); status.setForeground(new Color(195, 75, 75)); status.setText(cause.getMessage()); }
            }
        };
        worker.execute();
    }
}
