package com.salonepos;

import com.salonepos.components.UiKit;
import com.salonepos.config.AppConfig;
import com.salonepos.security.SessionManager;
import com.salonepos.services.SupabaseClient;
import com.salonepos.views.auth.LoginFrame;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiKit.initializeTheme();
            AppConfig config = AppConfig.load();
            SupabaseClient client = new SupabaseClient(config);
            SessionManager session = new SessionManager();
            new LoginFrame(client, session, config).setVisible(true);
        });
    }
}
