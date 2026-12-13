package chat.server;

import java.util.concurrent.ConcurrentHashMap;

/** Owns application-wide connected-client state and chat operations. */
public class ChatService {
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<String, ClientHandler>();

    public boolean login(String username, ClientHandler handler) {
        return clients.putIfAbsent(username, handler) == null;
    }

    public void disconnect(ClientHandler handler) {
        String username = handler.getUsername();
        if (username != null && clients.remove(username, handler)) {
            broadcast("LEFT " + username, handler);
            System.out.println("[DISCONNECT] " + username);
        }
    }

    public String users() {
        return "USERS " + String.join(",", clients.keySet());
    }

    public void broadcast(String message, ClientHandler excluded) {
        for (ClientHandler client : clients.values()) {
            if (client != excluded) client.send(message);
        }
    }

    public void broadcast(String message) { broadcast(message, null); }
    public int clientCount() { return clients.size(); }
}
