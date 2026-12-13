package filetransfer;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class FileClient {
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 3) {
            System.out.println("Usage: java filetransfer.FileClient <file-path> [host] [port]");
            return;
        }

        Path file = Paths.get(args[0]).toAbsolutePath().normalize();
        String host = args.length >= 2 ? args[1] : "localhost";
        int port = 5001;
        if (args.length == 3) {
            try {
                port = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                System.err.println("Invalid port number.");
                return;
            }
        }

        try {
            if (!Files.exists(file) || !Files.isRegularFile(file) || !Files.isReadable(file)) {
                throw new IOException("Selected file does not exist or cannot be read.");
            }
            long size = Files.size(file);
            if (size > TransferProtocol.MAX_FILE_SIZE) {
                throw new IOException("File exceeds the 50 MiB lab limit.");
            }

            System.out.println("Connecting to " + host + ":" + port + "...");
            try (Socket socket = new Socket(host, port);
                 DataOutputStream out = new DataOutputStream(
                         new BufferedOutputStream(socket.getOutputStream()));
                 DataInputStream in = new DataInputStream(
                         new BufferedInputStream(socket.getInputStream()));
                 BufferedInputStream fileIn = new BufferedInputStream(Files.newInputStream(file))) {

                socket.setSoTimeout(30000);
                TransferProtocol.writeHeader(out, file.getFileName().toString(), size);

                byte[] buffer = new byte[TransferProtocol.BUFFER_SIZE];
                long sent = 0;
                int count;
                int lastPercent = -1;
                while ((count = fileIn.read(buffer)) != -1) {
                    out.write(buffer, 0, count);
                    sent += count;
                    int percent = size == 0 ? 100 : (int) (sent * 100 / size);
                    if (percent != lastPercent) {
                        System.out.print("\rProgress: " + percent + "% (" + sent
                                + "/" + size + " bytes)");
                        lastPercent = percent;
                    }
                }
                out.flush();
                System.out.println();

                boolean success = in.readBoolean();
                String message = in.readUTF();
                long received = in.readLong();
                System.out.println("Server: " + message);
                System.out.println("Transferred: " + received + " bytes");
                if (!success) {
                    System.err.println("Transfer was rejected.");
                }
            }
        } catch (SocketTimeoutException ex) {
            System.err.println("Network operation timed out: " + ex.getMessage());
        } catch (IOException ex) {
            System.err.println("File transfer failed: " + ex.getMessage());
        }
    }
}
