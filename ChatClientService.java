package chat.client;

import java.io.*;
import java.net.*;
import java.util.function.Consumer;

/** Client networking API; GUI does not manipulate protocol strings or streams. */
public class ChatClientService {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Thread receiver;
    private volatile boolean connected;
    private Consumer<String> messageListener;

    public void setMessageListener(Consumer<String> listener) { this.messageListener = listener; }

    public synchronized void connectAndLogin(String host, int port, String username) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        out.println("LOGIN " + username);
        String response = in.readLine();
        if (!"OK LOGIN".equals(response)) {
            closeSocket();
            throw new IOException(response == null ? "Server closed connection" : response);
        }
        connected = true;
        receiver = new Thread(new Runnable() { public void run() { receiveLoop(); } }, "chat-client-receiver");
        receiver.setDaemon(true);
        receiver.start();
    }

    private void receiveLoop() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) notifyListener(line);
            if (connected) notifyListener("[Disconnected by server]");
        } catch (IOException ex) {
            if (connected) notifyListener("[Connection lost: " + ex.getMessage() + "]");
        } finally { connected = false; closeSocket(); }
    }

    private void notifyListener(String line) {
        Consumer<String> listener = messageListener;
        if (listener != null) listener.accept(line);
    }

    public synchronized void sendMessage(String text) throws IOException { send("MSG " + text); }
    public synchronized void requestUsers() throws IOException { send("USERS"); }
    public synchronized void ping() throws IOException { send("PING"); }

    private void send(String command) throws IOException {
        if (!connected || out == null) throw new IOException("Not connected");
        out.println(command);
        if (out.checkError()) throw new IOException("Could not write to server");
    }

    public synchronized void disconnect() {
        if (connected && out != null) out.println("QUIT");
        connected = false;
        closeSocket();
    }

    private synchronized void closeSocket() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
    }
    public boolean isConnected() { return connected; }
}
