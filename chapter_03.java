import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Scanner;

public class DNSResolver {
    public static void main(String[] args) {
        String hostname;

        if (args.length > 0) {
            hostname = args[0].trim();
        } else {
            try (Scanner scanner = new Scanner(System.in)) {
                System.out.print("Enter a hostname (example: example.com): ");
                hostname = scanner.nextLine().trim();
            }
        }

        if (hostname.isEmpty()) {
            System.out.println("Error: Hostname cannot be empty.");
            return;
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(hostname);

            System.out.println("Hostname: " + hostname);
            System.out.println("IP addresses returned by DNS:");

            for (int i = 0; i < addresses.length; i++) {
                System.out.println((i + 1) + ". " + addresses[i].getHostAddress());
            }
        } catch (UnknownHostException e) {
            System.out.println("Error: Unable to resolve hostname '" + hostname + "'.");
            System.out.println("Check the spelling and your network/DNS connection.");
        } catch (SecurityException e) {
            System.out.println("Error: The application is not allowed to perform DNS lookup.");
        }
    }
}
