import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Scanner;

public class NetworkInfo {
    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            try {
                InetAddress localHost = InetAddress.getLocalHost();
                System.out.println("===== Local Network Information =====");
                System.out.println("Host Name: " + localHost.getHostName());
                System.out.println("Local IP Address: " + localHost.getHostAddress());
            } catch (UnknownHostException e) {
                System.out.println("Error: Could not determine the local host information.");
            }

            System.out.print("\nEnter a hostname to resolve (example.com): ");
            String hostname = scanner.nextLine().trim();

            if (hostname.isEmpty()) {
                System.out.println("Error: Hostname cannot be empty.");
                return;
            }

            try {
                InetAddress address = InetAddress.getByName(hostname);
                System.out.println("Hostname: " + hostname);
                System.out.println("Resolved IP Address: " + address.getHostAddress());
            } catch (UnknownHostException e) {
                System.out.println("Error: Could not resolve hostname '" + hostname + "'.");
                System.out.println("Please check the hostname and your network connection.");
            }
        }
    }
}
