package com.p2pchat;

import com.p2pchat.view.MainFrame;

import javax.swing.*;

/**
 * Entry point aplikasi Java True P2P Chat (E2EE).
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
