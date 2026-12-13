package filetransfer;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class FileServer {
    private static final int PORT = 5001;
    private static final Path RECEIVE_DIR = Paths.get("received").toAbsolutePath().normalize();
    private static final AtomicInteger FILE_COUNTER = new AtomicInteger();

    public static void main(String[] args) {
        int port = PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ex) {
                System.err.println("Invalid port. Using " + PORT);
                port = PORT;
            }
        }

        ExecutorService pool = Executors.newFixedThreadPool(10);
        try {
            Files.createDirectories(RECEIVE_DIR);
            try (ServerSocket server = new ServerSocket(port)) {
                System.out.println("File server listening on port " + port);
                System.out.println("Saving files to: " + RECEIVE_DIR);
                System.out.println("Press Ctrl+C to stop.");
                while (!server.isClosed()) {
                    Socket client = server.accept();
                    pool.submit(() -> handleClient(client));
                }
            }
        } catch (SocketException ex) {
            System.out.println("Server socket closed.");
        } catch (IOException ex) {
            System.err.println("Server error: " + ex.getMessage());
        } finally {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException ex) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("Server stopped.");
        }
    }

    private static void handleClient(Socket socket) {
        String remote = String.valueOf(socket.getRemoteSocketAddress());
        Path tempFile = null;
        try (Socket client = socket;
             DataInputStream in = new DataInputStream(
                     new BufferedInputStream(client.getInputStream()));
             DataOutputStream out = new DataOutputStream(
                     new BufferedOutputStream(client.getOutputStream()))) {

            client.setSoTimeout(30000);
            TransferProtocol.Header header = TransferProtocol.readHeader(in);
            validateFilename(header.filename);
            if (header.size < 0 || header.size > TransferProtocol.MAX_FILE_SIZE) {
                sendResponse(out, false, "REJECTED: file size must be between 0 and 50 MiB", 0);
                return;
            }

            String safeName = Paths.get(header.filename).getFileName().toString();
            if (safeName.trim().isEmpty() || safeName.equals(".") || safeName.equals("..")) {
                sendResponse(out, false, "REJECTED: invalid filename", 0);
                return;
            }

            int id = FILE_COUNTER.incrementAndGet();
            String storedName = System.currentTimeMillis() + "_" + id + "_" + safeName;
            Path destination = RECEIVE_DIR.resolve(storedName).normalize();
            if (!destination.startsWith(RECEIVE_DIR)) {
                sendResponse(out, false, "REJECTED: unsafe destination", 0);
                return;
            }
            tempFile = RECEIVE_DIR.resolve(storedName + ".part");

            long remaining = header.size;
            long total = 0;
            byte[] buffer = new byte[TransferProtocol.BUFFER_SIZE];
            try (BufferedOutputStream fileOut =
                         new BufferedOutputStream(Files.newOutputStream(tempFile))) {
                while (remaining > 0) {
                    int wanted = (int) Math.min(buffer.length, remaining);
                    int count = in.read(buffer, 0, wanted);
                    if (count == -1) {
                        throw new EOFException("Connection ended before all file bytes arrived.");
                    }
                    fileOut.write(buffer, 0, count);
                    total += count;
                    remaining -= count;
                }
            }

            Files.move(tempFile, destination, StandardCopyOption.REPLACE_EXISTING);
            tempFile = null;
            sendResponse(out, true, "OK: file received as " + storedName, total);
            System.out.println("Received " + safeName + " (" + total + " bytes) from " + remote);
        } catch (IOException | RuntimeException ex) {
            System.err.println("Transfer from " + remote + " failed: " + ex.getMessage());
            // On a broken connection a response may no longer be possible.
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    System.err.println("Could not remove partial file: " + tempFile);
                }
            }
        }
    }

    private static void validateFilename(String filename) throws IOException {
        if (filename == null || filename.trim().isEmpty() || filename.length() > 240
                || filename.contains("/") || filename.contains("\\")
                || filename.equals(".") || filename.equals("..")) {
            throw new IOException("Invalid filename.");
        }
    }

    private static void sendResponse(DataOutputStream out, boolean success,
                                     String message, long bytes) throws IOException {
        out.writeBoolean(success);
        out.writeUTF(message);
        out.writeLong(bytes);
        out.flush();
    }
}
