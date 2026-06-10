package client;

import server.ChatServer;

import javax.swing.*;

public class ChatClient {
    public static void main(String[] args) {
        final String host = args.length > 0 ? args[0] : "localhost";
        final int port = args.length > 1 ? Integer.parseInt(args[1]) : ChatServer.DEFAULT_PORT;

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            LoginFrame frame = new LoginFrame(host, port);
            frame.setVisible(true);
        });
    }
}
