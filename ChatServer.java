package chat.server;

import chat.common.Protocol;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;

/** Server bootstrap: accept loop, fixed worker pool and graceful shutdown. */
public class ChatServer {
    private final int port;
    private final ExecutorService pool = Executors.newFixedThreadPool(20);
    private final ChatService service = new ChatService();
    private volatile boolean running;
    private ServerSocket serverSocket;

    public ChatServer(int port) { this.port = port; }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Chat server listening on port " + port);
        try {
            while (running) {
                Socket client = serverSocket.accept();
                System.out.println("[CONNECT] " + client.getRemoteSocketAddress());
                pool.submit(new ClientHandler(client, service));
            }
        } catch (IOException ex) {
            if (running) throw ex;
        } finally { stop(); }
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close(); }
        catch (IOException ignored) { }
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) pool.shutdownNow();
        } catch (InterruptedException ex) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("Chat server stopped. Active users: " + service.clientCount());
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Protocol.DEFAULT_PORT;
        final ChatServer server = new ChatServer(port);
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            public void run() { server.stop(); }
        }));
        server.start();
    }
}
