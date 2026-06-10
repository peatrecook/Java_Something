package client;

import common.Protocol;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

public class LoginFrame extends JFrame {
    private enum AuthMode { NONE, LOGIN, REGISTER }

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JLabel statusLabel;
    private ChatConnection connection;
    private final String host;
    private final int port;
    private AuthMode authMode = AuthMode.NONE;

    public LoginFrame(String host, int port) {
        this(host, port, null);
    }

    public LoginFrame(String host, int port, ChatConnection existingConnection) {
        super("Chat System - Login");
        this.host = host;
        this.port = port;
        this.connection = existingConnection;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 320);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 8, 0);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel title = new JLabel("Kmeet");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        panel.add(title, gbc);

        gbc.gridy++;
        panel.add(new JLabel("Login or register to join"), gbc);

        gbc.gridy++;
        gbc.insets = new Insets(12, 0, 4, 0);
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 8, 0);
        usernameField = new JTextField(18);
        panel.add(usernameField, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridy++;
        passwordField = new JPasswordField(18);
        panel.add(passwordField, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(12, 0, 8, 0);
        statusLabel = new JLabel(" ");
        panel.add(statusLabel, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 0, 0);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton loginBtn = new JButton("Login");
        JButton registerBtn = new JButton("Register");
        buttons.add(loginBtn);
        buttons.add(registerBtn);
        panel.add(buttons, gbc);

        add(panel);

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());
        getRootPane().setDefaultButton(loginBtn);

        if (connection != null) {
            passwordField.setText("");
            setStatus("Logged out. Sign in as another user.", false);
        }
    }

    private String username() {
        return usernameField.getText().trim();
    }

    private String password() {
        return new String(passwordField.getPassword());
    }

    private void setStatus(String msg, boolean error) {
        statusLabel.setText(msg);
        statusLabel.setForeground(error ? Color.RED : Color.DARK_GRAY);
    }

    private boolean ensureConnection() {
        if (connection != null && connection.isConnected()) {
            connection.setMessageHandler(this::onServerLine);
            return true;
        }
        try {
            connection = new ChatConnection(host, port);
            connection.connect();
            connection.setMessageHandler(this::onServerLine);
            connection.startListening();
            return true;
        } catch (IOException ex) {
            setStatus("Cannot connect to server. Start the server first.", true);
            return false;
        }
    }

    private void onServerLine(String line) {
        if (line.startsWith(Protocol.OK + ":")) {
            if (authMode == AuthMode.LOGIN) {
                authMode = AuthMode.NONE;
                String user = username();
                try {
                    SwingUtilities.invokeAndWait(() -> openChat(user));
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() ->
                            setStatus("Could not open chat window.", true));
                }
            } else if (authMode == AuthMode.REGISTER) {
                authMode = AuthMode.NONE;
                SwingUtilities.invokeLater(() ->
                        setStatus("Registered successfully. You can login now.", false));
            }
        } else if (line.startsWith(Protocol.FAIL + ":")) {
            if (authMode != AuthMode.NONE) {
                authMode = AuthMode.NONE;
                String msg = line.substring(Protocol.FAIL.length() + 1);
                SwingUtilities.invokeLater(() -> setStatus(msg, true));
            }
        }
    }

    private void doLogin() {
        if (username().isEmpty() || password().isEmpty()) {
            setStatus("Enter username and password.", true);
            return;
        }
        if (!ensureConnection()) {
            return;
        }
        try {
            authMode = AuthMode.LOGIN;
            setStatus("Logging in...", false);
            connection.login(username(), password());
        } catch (IOException ex) {
            authMode = AuthMode.NONE;
            setStatus("Connection lost.", true);
        }
    }

    private void doRegister() {
        if (username().isEmpty() || password().isEmpty()) {
            setStatus("Enter username and password.", true);
            return;
        }
        if (!ensureConnection()) {
            return;
        }
        try {
            authMode = AuthMode.REGISTER;
            setStatus("Registering...", false);
            connection.register(username(), password());
        } catch (IOException ex) {
            authMode = AuthMode.NONE;
            setStatus("Connection lost.", true);
        }
    }

    private void openChat(String username) {
        setVisible(false);
        ChatFrame chat = new ChatFrame(connection, username, host, port);
        chat.setVisible(true);
        dispose();
    }
}
