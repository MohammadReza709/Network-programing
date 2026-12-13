package chat.server;

import chat.common.Protocol;
import java.io.*;
import java.net.Socket;

/** Handles one persistent client session. */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ChatService service;
    private BufferedReader in;
    private PrintWriter out;
    private volatile String username;

    public ClientHandler(Socket socket, ChatService service) {
        this.socket = socket;
        this.service = service;
    }

    public String getUsername() { return username; }

    public synchronized void send(String line) {
        if (out != null) {
            out.println(line);
            if (out.checkError()) System.err.println("[WARN] Failed sending to " + username);
        }
    }

    @Override public void run() {
        try (Socket clientSocket = socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), "UTF-8"), true)) {
            in = reader;
            out = writer;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.length() > 1200) { send("ERR MESSAGE_TOO_LONG"); continue; }
                if (!handle(line)) break;
            }
        } catch (IOException ex) {
            System.out.println("[IO] Client session ended: " + ex.getMessage());
        } finally {
            service.disconnect(this);
        }
    }

    private boolean handle(String request) {
        String[] parts = request.split(" ", 2);
        String command = parts[0].toUpperCase();
        String data = parts.length > 1 ? parts[1] : "";
        switch (command) {
            case "LOGIN":
                if (username != null) { send("ERR ALREADY_LOGGED_IN"); return true; }
                if (!Protocol.validUsername(data)) { send("ERR INVALID_USERNAME"); return true; }
                if (!service.login(data, this)) { send("ERR USERNAME_IN_USE"); return true; }
                username = data;
                send("OK LOGIN");
                service.broadcast("JOINED " + username, this);
                System.out.println("[LOGIN] " + username);
                return true;
            case "MSG":
                if (username == null) { send("ERR NOT_AUTHENTICATED"); return true; }
                if (data.trim().isEmpty()) { send("ERR EMPTY_MESSAGE"); return true; }
                if (data.length() > Protocol.MAX_MESSAGE_LENGTH) { send("ERR MESSAGE_TOO_LONG"); return true; }
                service.broadcast("MSG " + username + " " + data);
                send("OK MESSAGE");
                return true;
            case "USERS":
                if (username == null) send("ERR NOT_AUTHENTICATED"); else send(service.users());
                return true;
            case "PING":
                send("PONG");
                return true;
            case "QUIT":
                send("BYE");
                return false;
            default:
                send("ERR INVALID_COMMAND");
                return true;
        }
    }
}
