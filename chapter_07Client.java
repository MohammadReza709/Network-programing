import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ChatClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = 5000;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                System.out.println("Invalid port. Use a number from 1 to 65535.");
                return;
            }
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 3000);
            socket.setSoTimeout(0);
            try (BufferedReader in = new BufferedReader(new InputStreamReader(
                        socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(
                        socket.getOutputStream(), StandardCharsets.UTF_8), true);
                 Scanner scanner = new Scanner(System.in)) {

                System.out.print("Username: ");
                String username = scanner.nextLine().trim();
                out.println("JOIN " + username);

                Thread receiver = new Thread(() -> {
                    try {
                        String response;
                        while ((response = in.readLine()) != null) {
                            System.out.println("\n" + response);
                            if (response.startsWith("BYE ")) break;
                            System.out.print("> ");
                        }
                    } catch (IOException ex) {
                        System.out.println("\nConnection closed: " + ex.getMessage());
                    }
                }, "chat-receiver");
                receiver.setDaemon(true);
                receiver.start();

                System.out.println("Commands: type a message, /users, /quit");
                while (scanner.hasNextLine()) {
                    String command = scanner.nextLine().trim();
                    if (command.equalsIgnoreCase("/users")) {
                        out.println("USERS");
                    } else if (command.equalsIgnoreCase("/quit")) {
                        out.println("QUIT");
                        break;
                    } else if (!command.isEmpty()) {
                        out.println("MSG " + command);
                    }
                }
            }
        } catch (UnknownHostException ex) {
            System.out.println("Unknown host: " + host);
        } catch (ConnectException ex) {
            System.out.println("Connection refused. Start the server first.");
        } catch (SocketTimeoutException ex) {
            System.out.println("Connection timed out.");
        } catch (IOException ex) {
            System.out.println("Network error: " + ex.getMessage());
        }
    }
}
