package client;

import common.Protocol;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ChatFrame extends JFrame {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ChatConnection connection;
    private final String username;
    private final String host;
    private final int port;
    private final JTextArea chatArea;
    private final JTextField messageField;
    private boolean awaitingClear;
    private boolean loggingOut;

    public ChatFrame(ChatConnection connection, String username, String host, int port) {
        super("Chat - " + username);
        this.connection = connection;
        this.username = username;
        this.host = host;
        this.port = port;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 450);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.add(new JLabel("Group Chat", SwingConstants.LEFT), BorderLayout.WEST);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerRight.add(new JLabel("Logged in as " + username));
        JButton clearBtn = new JButton("Clear History");
        JButton logoutBtn = new JButton("Logout");
        headerRight.add(clearBtn);
        headerRight.add(logoutBtn);
        header.add(headerRight, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        root.add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        messageField = new JTextField();
        JButton sendBtn = new JButton("Send");
        bottom.add(messageField, BorderLayout.CENTER);
        bottom.add(sendBtn, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        add(root);

        sendBtn.addActionListener(e -> sendMessage());
        clearBtn.addActionListener(e -> confirmClearHistory());
        logoutBtn.addActionListener(e -> doLogout());
        messageField.addActionListener(e -> sendMessage());
        getRootPane().setDefaultButton(sendBtn);

        appendSystem("Restoring previous messages...");

        connection.setMessageHandler(line ->
                SwingUtilities.invokeLater(() -> handleServerLine(line)));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (!loggingOut) {
                    connection.disconnect();
                }
            }
        });
    }

    private void doLogout() {
        loggingOut = true;
        try {
            if (connection.isConnected()) {
                connection.logout();
            }
        } catch (IOException ignored) {
        }
        connection.setMessageHandler(line -> {});
        LoginFrame login = new LoginFrame(host, port, connection);
        login.setVisible(true);
        dispose();
    }

    private void handleServerLine(String line) {
        if (line.startsWith(Protocol.HISTORY + ":start")) {
            chatArea.setText("");
            return;
        }
        if (line.equals(Protocol.END_HISTORY)) {
            appendSystem("Chat history restored. You are connected.");
            return;
        }
        if (line.startsWith(Protocol.HISTORY + ":")) {
            String entry = line.substring(Protocol.HISTORY.length() + 1);
            if (!"start".equals(entry)) {
                appendHistoryEntry(entry);
            }
            return;
        }
        if (line.startsWith(Protocol.MSG + ":")) {
            String entry = line.substring(Protocol.MSG.length() + 1);
            appendHistoryEntry(entry);
            return;
        }
        if (line.startsWith(Protocol.CLEARED + ":")) {
            awaitingClear = false;
            String clearedBy = line.substring(Protocol.CLEARED.length() + 1);
            chatArea.setText("");
            appendSystem("Chat history cleared by " + clearedBy);
            return;
        }
        if (line.startsWith(Protocol.OK + ":") && line.contains("History cleared")) {
            awaitingClear = false;
            chatArea.setText("");
            appendSystem("Chat history cleared successfully.");
            return;
        }
        if (line.startsWith(Protocol.FAIL + ":")) {
            String msg = line.substring(Protocol.FAIL.length() + 1);
            if (awaitingClear) {
                awaitingClear = false;
                appendSystem("Clear history failed: " + msg
                        + ". Close the server window and run run-server.bat again.");
            } else {
                appendSystem("Error: " + msg);
            }
        }
    }

    private void appendHistoryEntry(String entry) {
        int pipe = entry.indexOf('|');
        if (pipe < 0) {
            chatArea.append(entry + "\n");
            return;
        }
        String user = entry.substring(0, pipe);
        String msg = entry.substring(pipe + 1);
        String time = LocalTime.now().format(TIME_FMT);
        chatArea.append("[" + time + "] " + user + ": " + msg + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void appendSystem(String text) {
        chatArea.append("--- " + text + " ---\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void confirmClearHistory() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove all saved chat history for everyone?\n"
                        + "This clears the text file and cannot be undone.",
                "Clear History",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            clearHistory();
        }
    }

    private void clearHistory() {
        try {
            awaitingClear = true;
            connection.clearHistory();
        } catch (IOException ex) {
            awaitingClear = false;
            appendSystem("Failed to clear history. Connection lost.");
        }
    }

    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        try {
            connection.sendMessage(text);
            messageField.setText("");
        } catch (IOException ex) {
            appendSystem("Failed to send message. Connection lost.");
        }
    }
}
