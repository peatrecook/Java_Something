package client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class ChatConnection {
    private final String host;
    private final int port;
    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;
    private Thread listenerThread;
    private volatile boolean running;
    private volatile Consumer<String> messageHandler = line -> {};

    public ChatConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void connect() throws IOException {
        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        running = true;
    }

    public void setMessageHandler(Consumer<String> handler) {
        messageHandler = handler != null ? handler : line -> {};
    }

    public void startListening() {
        if (listenerThread != null && listenerThread.isAlive()) {
            return;
        }
        listenerThread = new Thread(() -> {
            try {
                String line;
                while (running && (line = in.readLine()) != null) {
                    messageHandler.accept(line);
                }
            } catch (IOException ignored) {
            }
        }, "chat-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    public synchronized void send(String line) throws IOException {
        out.write(line);
        out.newLine();
        out.flush();
    }

    public void register(String username, String password) throws IOException {
        send(common.Protocol.REGISTER + ":" + username + ":" + password);
    }

    public void login(String username, String password) throws IOException {
        send(common.Protocol.LOGIN + ":" + username + ":" + password);
    }

    public void sendMessage(String text) throws IOException {
        send(common.Protocol.MSG + ":" + text);
    }

    public void clearHistory() throws IOException {
        send(common.Protocol.CLEAR);
    }

    public void logout() throws IOException {
        send(common.Protocol.LOGOUT);
    }

    public void disconnect() {
        running = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }
}
