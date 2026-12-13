import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

class Server {
    private String name;
    private String host;
    private int port;
    private String protocol;

    public Server(String name, String host, int port, String protocol) {
        setName(name);
        setHost(host);
        setPort(port);
        setProtocol(protocol);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Server name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("Host cannot be empty.");
        }
        this.host = host.trim();
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535.");
        }
        this.port = port;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        if (protocol == null || protocol.trim().isEmpty()) {
            throw new IllegalArgumentException("Protocol cannot be empty.");
        }
        this.protocol = protocol.trim().toUpperCase();
    }

    public String endpoint() {
        return host + ":" + port;
    }

    @Override
    public String toString() {
        return String.format("Name: %-12s Host: %-18s Port: %-5d Protocol: %-6s Endpoint: %s",
                name, host, port, protocol, endpoint());
    }
}

public class ServerDirectory {
    public static void main(String[] args) {
        List<Server> servers = new ArrayList<>();
        Map<String, Server> serverMap = new HashMap<>();

        // Add at least five Server objects to the ArrayList.
        addServer(servers, serverMap, new Server("Web-HTTP", "example.com", 80, "HTTP"));
        addServer(servers, serverMap, new Server("Web-HTTPS", "example.com", 443, "HTTPS"));
        addServer(servers, serverMap, new Server("Mail-SMTP", "mail.example.com", 25, "SMTP"));
        addServer(servers, serverMap, new Server("File-FTP", "ftp.example.com", 21, "FTP"));
        addServer(servers, serverMap, new Server("Secure-SSH", "192.168.1.10", 22, "SSH"));

        System.out.println("========== SERVER DIRECTORY ==========");
        System.out.println("All registered servers:");
        displayServers(servers);

        Scanner input = new Scanner(System.in);

        System.out.print("\nEnter a protocol to search (HTTP, HTTPS, SMTP, FTP, SSH): ");
        String requestedProtocol = input.nextLine().trim();
        searchByProtocol(servers, requestedProtocol);

        System.out.print("\nEnter a server name to retrieve from HashMap: ");
        String requestedName = input.nextLine().trim();
        Server foundServer = serverMap.get(requestedName.toLowerCase());

        if (foundServer != null) {
            System.out.println("Server found:");
            System.out.println(foundServer);
        } else {
            System.out.println("No server found with name: " + requestedName);
        }

        input.close();
    }

    private static void addServer(List<Server> servers, Map<String, Server> serverMap, Server server) {
        servers.add(server);
        serverMap.put(server.getName().toLowerCase(), server);
    }

    private static void displayServers(List<Server> servers) {
        for (Server server : servers) {
            System.out.println(server);
        }
    }

    private static void searchByProtocol(List<Server> servers, String protocol) {
        System.out.println("\nServers using protocol " + protocol.toUpperCase() + ":");
        boolean found = false;

        for (Server server : servers) {
            if (server.getProtocol().equalsIgnoreCase(protocol)) {
                System.out.println(server);
                found = true;
            }
        }

        if (!found) {
            System.out.println("No server found for this protocol.");
        }
    }
}
