package server;

import common.Protocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Multi-client chat server. Users and messages are stored in text files under data/.
 */
public class ChatServer {
    public static final int DEFAULT_PORT = 5000;
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.txt");
    private static final Path MESSAGES_FILE = DATA_DIR.resolve("messages.txt");

    private final int port;
    private final CopyOnWriteArrayList<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private ServerSocket serverSocket;

    public ChatServer(int port) {
        this.port = port;
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        ChatServer server = new ChatServer(port);
        server.start();
    }

    public void start() {
        ensureDataFiles();
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
        try (ServerSocket socket = new ServerSocket(port)) {
            serverSocket = socket;
            System.out.println("Chat server listening on port " + port);
            System.out.println("Supported commands: REGISTER, LOGIN, LOGOUT, MSG, CLEAR");
            System.out.println("Users file: " + USERS_FILE.toAbsolutePath());
            System.out.println("Messages file: " + MESSAGES_FILE.toAbsolutePath());
            while (true) {
                Socket clientSocket = socket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                clients.add(handler);
                new Thread(handler, "client-" + clientSocket.getPort()).start();
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                System.err.println("Server error: " + e.getMessage());
            }
        }
    }

    private void shutdown() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        for (ClientHandler client : clients) {
            client.closeQuietly();
        }
    }

    private void ensureDataFiles() {
        try {
            Files.createDirectories(DATA_DIR);
            if (!Files.exists(USERS_FILE)) {
                Files.createFile(USERS_FILE);
            }
            if (!Files.exists(MESSAGES_FILE)) {
                Files.createFile(MESSAGES_FILE);
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not create data files", e);
        }
    }

    public synchronized boolean registerUser(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return false;
        }
        String user = username.trim();
        if (findUserLine(user) != null) {
            return false;
        }
        appendLine(USERS_FILE, user + ":" + password);
        return true;
    }

    public synchronized boolean loginUser(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        String line = findUserLine(username.trim());
        if (line == null) {
            return false;
        }
        int idx = line.indexOf(':');
        String stored = line.substring(idx + 1);
        return stored.equals(password);
    }

    private String findUserLine(String username) {
        List<String> lines = readAllLines(USERS_FILE);
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            int idx = line.indexOf(':');
            if (idx > 0 && line.substring(0, idx).equals(username)) {
                return line;
            }
        }
        return null;
    }

    public List<String> loadMessageHistory() {
        return readAllLines(MESSAGES_FILE);
    }

    public synchronized boolean clearMessageHistory(String clearedBy) {
        try {
            Files.write(MESSAGES_FILE, new byte[0]);
            String notice = Protocol.CLEARED + ":" + clearedBy;
            for (ClientHandler client : clients) {
                if (client.isLoggedIn()) {
                    client.sendLine(notice);
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public synchronized void saveAndBroadcast(String username, String message, ClientHandler sender) {
        String entry = username + "|" + message.replace('\n', ' ').replace('\r', ' ');
        appendLine(MESSAGES_FILE, entry);
        String outbound = Protocol.MSG + ":" + entry;
        for (ClientHandler client : clients) {
            if (client.isLoggedIn()) {
                client.sendLine(outbound);
            }
        }
    }

    public void removeClient(ClientHandler handler) {
        clients.remove(handler);
    }

    private static List<String> readAllLines(Path path) {
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    private static void appendLine(Path path, String line) {
        try (BufferedWriter writer = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            throw new RuntimeException("Failed to write " + path, e);
        }
    }
}
