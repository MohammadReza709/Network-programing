package studentmanagement.client;

import studentmanagement.protocol.Protocol;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class StudentClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = 5050;
        if (args.length > 1) {
            try { port = Integer.parseInt(args[1]); }
            catch (NumberFormatException ex) {
                System.err.println("Invalid port.");
                return;
            }
        }

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(
                     socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                     socket.getOutputStream(), StandardCharsets.UTF_8), true);
             Scanner scanner = new Scanner(System.in, "UTF-8")) {

            System.out.println("Connected to Student Server " + host + ":" + port);
            boolean running = true;
            while (running) {
                showMenu();
                System.out.print("Choose: ");
                String choice = scanner.nextLine().trim();
                String request = buildRequest(choice, scanner);
                if (request == null) continue;
                out.println(request);
                if ("LIST".equals(choice)) {
                    String header = in.readLine();
                    if (header == null) throw new IOException("Server closed the connection.");
                    showList(header, in);
                } else {
                    String response = in.readLine();
                    if (response == null) throw new IOException("Server closed the connection.");
                    showResponse(response);
                }
                if ("QUIT".equals(choice)) running = false;
            }
        } catch (IOException ex) {
            System.err.println("Connection error: " + ex.getMessage());
            System.err.println("Make sure MySQL and StudentServer are running.");
        }
    }

    private static void showMenu() {
        System.out.println("\n========== STUDENT MANAGEMENT ==========");
        System.out.println("1. Add student");
        System.out.println("2. Find student");
        System.out.println("3. List all students");
        System.out.println("4. Update student");
        System.out.println("5. Delete student");
        System.out.println("0. Exit");
    }

    private static String buildRequest(String choice, Scanner sc) {
        try {
            switch (choice) {
                case "1":
                    System.out.print("Name: "); String name = sc.nextLine();
                    System.out.print("Email: "); String email = sc.nextLine();
                    System.out.print("Department: "); String dept = sc.nextLine();
                    return "ADD|" + Protocol.encode(name) + "|" + Protocol.encode(email) + "|" + Protocol.encode(dept);
                case "2":
                    System.out.print("Student ID: "); return "FIND|" + sc.nextLine().trim();
                case "3": return "LIST";
                case "4":
                    System.out.print("Student ID: "); String id = sc.nextLine().trim();
                    System.out.print("New name: "); name = sc.nextLine();
                    System.out.print("New email: "); email = sc.nextLine();
                    System.out.print("New department: "); dept = sc.nextLine();
                    return "UPDATE|" + id + "|" + Protocol.encode(name) + "|" + Protocol.encode(email)
                            + "|" + Protocol.encode(dept);
                case "5":
                    System.out.print("Student ID: "); return "DELETE|" + sc.nextLine().trim();
                case "0": return "QUIT";
                default:
                    System.out.println("Invalid menu choice.");
                    return null;
            }
        } catch (Exception ex) {
            System.out.println("Could not build request: " + ex.getMessage());
            return null;
        }
    }

    private static void showResponse(String line) {
        String[] p = Protocol.split(line);
        if ("OK".equals(p[0])) {
            System.out.println("SUCCESS: " + decode(p, 1));
            if (p.length > 2) System.out.println("ID: " + decode(p, 2));
        } else if ("ERR".equals(p[0])) {
            System.out.println("ERROR [" + (p.length > 1 ? p[1] : "UNKNOWN") + "]: "
                    + (p.length > 2 ? decode(p, 2) : "Request failed."));
        } else if ("STUDENT".equals(p[0])) {
            showStudent(p);
        } else {
            System.out.println(line);
        }
    }

    private static void showList(String header, BufferedReader in) throws IOException {
        String[] h = Protocol.split(header);
        if (h.length != 2 || !"LIST".equals(h[0])) {
            showResponse(header);
            return;
        }
        int count = Integer.parseInt(h[1]);
        System.out.println("\nID | NAME | EMAIL | DEPARTMENT | CREATED");
        System.out.println("--------------------------------------------------------------");
        for (int i = 0; i < count; i++) {
            String row = in.readLine();
            if (row == null) throw new IOException("Incomplete LIST response.");
            showResponse(row);
        }
        if (count == 0) System.out.println("No students found.");
    }

    private static void showStudent(String[] p) {
        if (p.length != 6) {
            System.out.println("Malformed student response.");
            return;
        }
        System.out.println("ID: " + p[1]);
        System.out.println("Name: " + decode(p, 2));
        System.out.println("Email: " + decode(p, 3));
        System.out.println("Department: " + decode(p, 4));
        System.out.println("Created: " + decode(p, 5));
    }

    private static String decode(String[] p, int index) {
        try { return Protocol.decode(p[index]); }
        catch (RuntimeException ex) { return "(invalid response field)"; }
    }
}
