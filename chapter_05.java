import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Scanner;

/**
 * Network Connection Tester
 * Checks DNS resolution and attempts a TCP connection to a host and port.
 */
public class NetworkConnectionTester {
    private static final int DEFAULT_TIMEOUT_MS = 3000;
    private static final int MAX_TIMEOUT_MS = 120000;

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("====================================");
            System.out.println("       JAVA NETWORK TESTER");
            System.out.println("====================================");

            String host = readHost(scanner);
            int port = readPort(scanner);
            int timeout = readTimeout(scanner);

            testConnection(host, port, timeout);
        }
    }

    private static String readHost(Scanner scanner) {
        while (true) {
            System.out.print("Enter hostname (e.g. example.com): ");
            String host = scanner.nextLine().trim();
            if (!host.isEmpty()) {
                return host;
            }
            System.out.println("[INPUT ERROR] Hostname cannot be empty. Please try again.");
        }
    }

    private static int readPort(Scanner scanner) {
        while (true) {
            System.out.print("Enter port (1-65535): ");
            String value = scanner.nextLine().trim();
            try {
                int port = Integer.parseInt(value);
                if (port < 1 || port > 65535) {
                    throw new IllegalArgumentException("Port must be between 1 and 65535.");
                }
                return port;
            } catch (NumberFormatException ex) {
                System.out.println("[INPUT ERROR] Port must be a valid integer.");
                System.out.println("[DEVELOPER] " + ex.getClass().getSimpleName()
                        + ": " + ex.getMessage());
            } catch (IllegalArgumentException ex) {
                System.out.println("[INPUT ERROR] " + ex.getMessage());
                System.out.println("[DEVELOPER] " + ex.getClass().getSimpleName()
                        + ": " + ex.getMessage());
            }
        }
    }

    private static int readTimeout(Scanner scanner) {
        while (true) {
            System.out.print("Connection timeout in milliseconds (default 3000): ");
            String value = scanner.nextLine().trim();
            if (value.isEmpty()) {
                return DEFAULT_TIMEOUT_MS;
            }
            try {
                int timeout = Integer.parseInt(value);
                if (timeout < 1 || timeout > MAX_TIMEOUT_MS) {
                    throw new IllegalArgumentException(
                            "Timeout must be between 1 and 120000 milliseconds.");
                }
                return timeout;
            } catch (NumberFormatException ex) {
                System.out.println("[INPUT ERROR] Timeout must be a valid integer.");
            } catch (IllegalArgumentException ex) {
                System.out.println("[INPUT ERROR] " + ex.getMessage());
            }
        }
    }

    private static void testConnection(String host, int port, int timeout) {
        System.out.println("\n--- DNS LOOKUP ---");
        try {
            InetAddress address = InetAddress.getByName(host);
            System.out.println("Resolved IP: " + address.getHostAddress());

            System.out.println("\n--- TCP CONNECTION ---");
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(address, port), timeout);
                System.out.println("[SUCCESS] TCP connection established.");
                System.out.println("Remote address: " + socket.getInetAddress().getHostAddress());
                System.out.println("Remote port: " + socket.getPort());
            }
        } catch (UnknownHostException ex) {
            System.out.println("[USER] Could not find the server. Check the hostname.");
            logDiagnostic("UnknownHostException", ex, host, port, timeout);
        } catch (ConnectException ex) {
            System.out.println("[USER] Connection refused. The server may be offline or the port may be closed.");
            logDiagnostic("ConnectException", ex, host, port, timeout);
        } catch (SocketTimeoutException ex) {
            System.out.println("[USER] The connection timed out. Please try again later.");
            logDiagnostic("SocketTimeoutException", ex, host, port, timeout);
        } catch (IOException ex) {
            System.out.println("[USER] A network input/output error occurred.");
            logDiagnostic("IOException", ex, host, port, timeout);
        } catch (IllegalArgumentException ex) {
            // Protects against invalid address/connection arguments.
            System.out.println("[USER] Invalid connection settings: " + ex.getMessage());
            logDiagnostic("IllegalArgumentException", ex, host, port, timeout);
        }
    }

    private static void logDiagnostic(String type, Exception ex,
                                      String host, int port, int timeout) {
        System.out.println("[DEVELOPER DIAGNOSTICS]");
        System.out.println("Exception: " + type);
        System.out.println("Message: " + ex.getMessage());
        System.out.println("Target: " + host + ":" + port);
        System.out.println("Timeout: " + timeout + " ms");
        System.out.println("Cause: " + ex.getCause());
    }
}
