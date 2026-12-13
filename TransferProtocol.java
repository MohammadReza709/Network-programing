package filetransfer;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Binary protocol shared by the TCP client and server.
 *
 * Request:
 *   int    magic
 *   short  version
 *   UTF    filename (DataOutputStream.writeUTF format)
 *   long   file size
 *   bytes  exactly fileSize bytes
 *
 * Response:
 *   boolean success
 *   UTF     status/message
 *   long    received byte count
 */
public final class TransferProtocol {
    public static final int MAGIC = 0x4A465431; // "JFT1"
    public static final short VERSION = 1;
    public static final long MAX_FILE_SIZE = 50L * 1024L * 1024L; // 50 MiB
    public static final int BUFFER_SIZE = 8192;

    private TransferProtocol() { }

    public static void writeHeader(DataOutputStream out, String filename, long size)
            throws IOException {
        out.writeInt(MAGIC);
        out.writeShort(VERSION);
        out.writeUTF(filename);
        out.writeLong(size);
        out.flush();
    }

    public static Header readHeader(DataInputStream in) throws IOException {
        int magic = in.readInt();
        if (magic != MAGIC) {
            throw new IOException("Invalid protocol signature.");
        }
        short version = in.readShort();
        if (version != VERSION) {
            throw new IOException("Unsupported protocol version: " + version);
        }
        String filename = in.readUTF();
        long size = in.readLong();
        return new Header(filename, size);
    }

    public static final class Header {
        public final String filename;
        public final long size;

        public Header(String filename, long size) {
            this.filename = filename;
            this.size = size;
        }
    }
}
