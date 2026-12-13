package studentmanagement.server;

import studentmanagement.dao.JdbcStudentDAO;
import studentmanagement.dao.StudentDAO;
import studentmanagement.model.Student;
import studentmanagement.protocol.Protocol;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class StudentServer {
    private static final int DEFAULT_PORT = 5050;
    private static final int MAX_WORKERS = 10;
    private final StudentDAO dao = new JdbcStudentDAO();

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); }
            catch (NumberFormatException ex) {
                System.err.println("Invalid port; using " + DEFAULT_PORT);
                port = DEFAULT_PORT;
            }
        }
        new StudentServer().start(port);
    }

    private void start(int port) {
        ExecutorService pool = Executors.newFixedThreadPool(MAX_WORKERS);
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Student Management Server listening on port " + port);
            System.out.println("Database: " + studentmanagement.config.DatabaseConfig.getUrl());
            while (!server.isClosed()) {
                Socket client = server.accept();
                pool.submit(() -> handle(client));
            }
        } catch (SocketException ex) {
            System.out.println("Server socket closed.");
        } catch (IOException ex) {
            System.err.println("Server error: " + ex.getMessage());
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(5, TimeUnit.SECONDS)) pool.shutdownNow();
            } catch (InterruptedException ex) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void handle(Socket socket) {
        try (Socket client = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(
                     client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(
                     client.getOutputStream(), StandardCharsets.UTF_8), true)) {
            client.setSoTimeout(60000);
            String request;
            while ((request = in.readLine()) != null) {
                String response = process(request);
                out.println(response);
                if ("QUIT".equals(request)) break;
            }
        } catch (IOException ex) {
            System.err.println("Client connection ended: " + ex.getMessage());
        }
    }

    private String process(String request) {
        try {
            String[] p = Protocol.split(request);
            if (p.length == 0) return Protocol.error("BAD_REQUEST", "Empty request.");
            switch (p[0]) {
                case "ADD": {
                    require(p, 4);
                    String name = text(p[1]), email = text(p[2]), dept = text(p[3]);
                    validate(name, email, dept);
                    int id = dao.insert(name, email, dept);
                    return Protocol.ok("Student added.", String.valueOf(id));
                }
                case "FIND": {
                    require(p, 2);
                    int id = positiveId(p[1]);
                    Optional<Student> s = dao.findById(id);
                    return s.map(student -> studentResponse(student))
                            .orElseGet(() -> Protocol.error("NOT_FOUND", "No student found with ID " + id));
                }
                case "LIST": {
                    require(p, 1);
                    List<Student> students = dao.findAll();
                    StringBuilder response = new StringBuilder("LIST|").append(students.size());
                    for (Student s : students) {
                        response.append('\n').append(studentResponse(s));
                    }
                    return response.toString();
                }
                case "UPDATE": {
                    require(p, 5);
                    int id = positiveId(p[1]);
                    String name = text(p[2]), email = text(p[3]), dept = text(p[4]);
                    validate(name, email, dept);
                    boolean updated = dao.update(id, name, email, dept);
                    return updated ? Protocol.ok("Student updated.")
                            : Protocol.error("NOT_FOUND", "No student found with ID " + id);
                }
                case "DELETE": {
                    require(p, 2);
                    int id = positiveId(p[1]);
                    boolean deleted = dao.delete(id);
                    return deleted ? Protocol.ok("Student deleted.")
                            : Protocol.error("NOT_FOUND", "No student found with ID " + id);
                }
                case "QUIT":
                    require(p, 1);
                    return Protocol.ok("Goodbye.");
                default:
                    return Protocol.error("UNKNOWN_COMMAND", "Supported commands: ADD, FIND, LIST, UPDATE, DELETE, QUIT.");
            }
        } catch (IllegalArgumentException ex) {
            return Protocol.error("INVALID_INPUT", ex.getMessage());
        } catch (SQLException ex) {
            String message = ex.getMessage() == null ? "Database operation failed." : ex.getMessage();
            if ("23000".equals(ex.getSQLState())) {
                return Protocol.error("CONSTRAINT", "Duplicate email or database constraint violation.");
            }
            System.err.println("Database error [" + ex.getSQLState() + "]: " + message);
            return Protocol.error("DATABASE_ERROR", "Database operation failed. Check server configuration.");
        } catch (RuntimeException ex) {
            return Protocol.error("BAD_REQUEST", "Malformed request.");
        }
    }

    private String studentResponse(Student s) {
        return "STUDENT|" + s.getId() + "|" + Protocol.encode(s.getName()) + "|"
                + Protocol.encode(s.getEmail()) + "|" + Protocol.encode(s.getDepartment()) + "|"
                + Protocol.encode(s.getCreatedAt());
    }

    private static void require(String[] parts, int count) {
        if (parts.length != count) throw new IllegalArgumentException("Incorrect number of command fields.");
    }

    private static String text(String encoded) {
        try { return Protocol.decode(encoded); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Invalid encoded text field."); }
    }

    private static int positiveId(String value) {
        try {
            int id = Integer.parseInt(value);
            if (id <= 0) throw new IllegalArgumentException("ID must be a positive integer.");
            return id;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("ID must be a positive integer.");
        }
    }

    private static void validate(String name, String email, String department) {
        if (name.trim().isEmpty() || name.length() > 100)
            throw new IllegalArgumentException("Name is required (maximum 100 characters).");
        if (email.trim().isEmpty() || email.length() > 150 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Enter a valid email (maximum 150 characters).");
        if (department.length() > 100)
            throw new IllegalArgumentException("Department must be at most 100 characters.");
    }
}
