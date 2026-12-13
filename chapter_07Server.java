import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.*;

public class ChatServer {
    private static final int DEFAULT_PORT = 5000;
    private static final int THREAD_COUNT = 10;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);
    private volatile boolean running = true;
    private ServerSocket serverSocket;

    public void start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("Chat server listening on port " + port);
        System.out.println("Fixed thread pool size: " + THREAD_COUNT);

        try {
            while (running) {
                Socket socket = serverSocket.accept();
                socket.setSoTimeout(0);
                pool.submit(new ClientHandler(socket));
            }
        } catch (SocketException ex) {
            if (running) {
                System.err.println("Server socket error: " + ex.getMessage());
            }
        } finally {
            stop();
        }
    }

    private void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ex) {
            System.err.println("Error closing server: " + ex.getMessage());
        }
        for (ClientHandler handler : clients.values()) {
            handler.closeConnection();
        }
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException ex) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("Server stopped.");
    }

    private void broadcast(String message, String excludedUsername) {
        for (Map.Entry<String, ClientHandler> entry : clients.entrySet()) {
            if (!entry.getKey().equals(excludedUsername)) {
                entry.getValue().send(message);
            }
        }
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String username;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (Socket clientSocket = socket;
                 BufferedReader reader = new BufferedReader(new InputStreamReader(
                         clientSocket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                         clientSocket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                this.in = reader;
                this.out = writer;
                send("WELCOME Send JOIN <username> to enter.");

                String line;
                while ((line = in.readLine()) != null) {
                    if (username == null) {
                        handleJoin(line);
                        continue;
                    }
                    if (line.startsWith("MSG ")) {
                        String message = line.substring(4).trim();
                        if (!message.isEmpty()) {
                            System.out.println("[" + Thread.currentThread().getName()
                                    + "] " + username + ": " + message);
                            broadcast("MSG " + username + ": " + message, null);
                        } else {
                            send("ERROR Message cannot be empty.");
                        }
                    } else if ("USERS".equalsIgnoreCase(line.trim())) {
                        send("USERS " + String.join(", ", clients.keySet()));
                    } else if ("QUIT".equalsIgnoreCase(line.trim())) {
                        send("BYE Goodbye " + username);
                        break;
                    } else {
                        send("ERROR Unknown command. Use MSG, USERS or QUIT.");
                    }
                }
            } catch (IOException ex) {
                System.out.println("Client connection error: " + ex.getMessage());
            } finally {
                if (username != null && clients.remove(username, this)) {
                    broadcast("SYSTEM " + username + " left the chat.", null);
                    System.out.println(username + " disconnected.");
                }
            }
        }

        private void handleJoin(String line) {
            if (!line.startsWith("JOIN ")) {
                send("ERROR First command must be JOIN <username>.");
                return;
            }
            String requested = line.substring(5).trim();
            if (!requested.matches("[A-Za-z0-9_]{3,20}")) {
                send("ERROR Username must be 3-20 letters, digits or underscores.");
                return;
            }
            if (clients.putIfAbsent(requested, this) != null) {
                send("ERROR Username already in use.");
                return;
            }
            username = requested;
            send("OK JOIN " + username);
            broadcast("SYSTEM " + username + " joined the chat.", username);
            System.out.println(username + " joined from " + socket.getRemoteSocketAddress());
        }

        synchronized void send(String message) {
            if (out != null) {
                out.println(message);
                if (out.checkError()) {
                    System.err.println("Could not send message to " + username);
                }
            }
        }

        void closeConnection() {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Connection is already closing.
            }
        }
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
                if (port < 1 || port > 65535) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                System.err.println("Usage: java ChatServer [port 1-65535]");
                return;
            }
        }
        try {
            new ChatServer().start(port);
        } catch (IOException ex) {
            System.err.println("Unable to start server: " + ex.getMessage());
        }
    }
}
