package sh.aki.boundgrave.grave;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Before and after a player-file save. Null means the grave does not exist on that side. */
record GraveChange(UUID receipt, UUID player, GraveRecord before, GraveRecord after) {
    UUID id() {
        return (before == null ? after : before).id();
    }

    void write(Path tmp) throws IOException {
        try (var out = new DataOutputStream(Files.newOutputStream(tmp))) {
            out.writeUTF(receipt.toString());
            out.writeUTF(player.toString());
            write(out, before);
            write(out, after);
        }
    }

    private static void write(DataOutputStream out, GraveRecord grave) throws IOException {
        byte[] bytes = grave == null ? new byte[0] : GraveCodec.encode(grave);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    static GraveChange read(Path file) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(file))) {
            var change = new GraveChange(UUID.fromString(in.readUTF()), UUID.fromString(in.readUTF()), read(in), read(in));
            if (change.before == null && change.after == null || in.read() != -1
                    || !file.getFileName().toString().equals(change.id() + ".pending"))
                throw new IOException("Invalid grave journal " + file);
            return change;
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid grave journal " + file, e);
        }
    }

    private static GraveRecord read(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length == 0) return null;
        if (length < 0 || length > in.available()) throw new IOException("Truncated grave change");
        return GraveCodec.decode(in.readNBytes(length));
    }
}
