package server;

import common.Protocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ChatServer server;
    private BufferedReader in;
    private BufferedWriter out;
    private String username;
    private boolean loggedIn;

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                handleCommand(line);
            }
        } catch (IOException e) {
            // client disconnected
        } finally {
            closeQuietly();
            server.removeClient(this);
        }
    }

    private void handleCommand(String line) throws IOException {
        if (line == null || line.isBlank()) {
            return;
        }
        String trimmed = line.trim();

        if (trimmed.startsWith(Protocol.REGISTER + ":")) {
            handleRegister(trimmed);
        } else if (trimmed.startsWith(Protocol.LOGIN + ":")) {
            handleLogin(trimmed);
        } else if (trimmed.startsWith(Protocol.MSG + ":")) {
            handleMessage(trimmed);
        } else if (isClearHistoryCommand(trimmed)) {
            handleClearHistory();
        } else if (Protocol.LOGOUT.equals(trimmed)) {
            handleLogout();
        } else {
            sendLine(Protocol.FAIL + ":Unknown command");
        }
    }

    private void handleRegister(String line) throws IOException {
        String[] parts = line.split(":", 3);
        if (parts.length < 3) {
            sendLine(Protocol.FAIL + ":Invalid register format");
            return;
        }
        boolean ok = server.registerUser(parts[1], parts[2]);
        sendLine(ok ? Protocol.OK + ":Registered" : Protocol.FAIL + ":Username already exists");
    }

    private void handleLogin(String line) throws IOException {
        String[] parts = line.split(":", 3);
        if (parts.length < 3) {
            sendLine(Protocol.FAIL + ":Invalid login format");
            return;
        }
        boolean ok = server.loginUser(parts[1], parts[2]);
        if (ok) {
            username = parts[1].trim();
            loggedIn = true;
            sendLine(Protocol.OK + ":Welcome " + username);
            sendHistory();
        } else {
            sendLine(Protocol.FAIL + ":Invalid username or password");
        }
    }

    private void handleMessage(String line) throws IOException {
        if (!loggedIn) {
            sendLine(Protocol.FAIL + ":Login required");
            return;
        }
        String message = line.substring(Protocol.MSG.length() + 1);
        if (!message.isBlank()) {
            server.saveAndBroadcast(username, message, this);
        }
    }

    private void handleLogout() throws IOException {
        loggedIn = false;
        username = null;
        sendLine(Protocol.OK + ":Logged out");
    }

    private void handleClearHistory() throws IOException {
        if (!loggedIn) {
            sendLine(Protocol.FAIL + ":Login required");
            return;
        }
        boolean ok = server.clearMessageHistory(username);
        if (ok) {
            sendLine(Protocol.OK + ":History cleared");
        } else {
            sendLine(Protocol.FAIL + ":Could not clear history");
        }
    }

    private static boolean isClearHistoryCommand(String line) {
        return Protocol.CLEAR_HISTORY.equals(line)
                || Protocol.CLEAR.equals(line)
                || line.startsWith(Protocol.CLEAR_HISTORY + ":")
                || line.startsWith(Protocol.CLEAR + ":");
    }

    private void sendHistory() throws IOException {
        List<String> history = server.loadMessageHistory();
        sendLine(Protocol.HISTORY + ":start");
        for (String entry : history) {
            if (!entry.isBlank()) {
                sendLine(Protocol.HISTORY + ":" + entry);
            }
        }
        sendLine(Protocol.END_HISTORY);
    }

    public synchronized void sendLine(String line) {
        try {
            out.write(line);
            out.newLine();
            out.flush();
        } catch (IOException ignored) {
        }
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void closeQuietly() {
        loggedIn = false;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
