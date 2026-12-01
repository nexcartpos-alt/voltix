package com.voltix;

import com.voltix.ui.MainWindow;

import javax.swing.*;
import java.awt.Insets;

public final class VoltixApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UIManager.put("TabbedPane.contentBorderInsets", new Insets(0, 0, 0, 0));
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            try {
                UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf"); // modern look when the dependency is present
            } catch (Exception flatMissing) {
                try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            }
            new MainWindow().setVisible(true);
        });
    }
}
