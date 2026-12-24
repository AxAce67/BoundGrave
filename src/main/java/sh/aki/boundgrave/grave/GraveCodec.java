package sh.aki.boundgrave.grave;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Binary form of a grave file. */
public final class GraveCodec {

    static final int FORMAT = 1;
    /** Also holds the tier and the killer. Only written when there is one, so older versions can read the rest. */
    static final int FORMAT_EXTRA = 2;
    private static final int MAX_ITEMS = 65535;

    private GraveCodec() {
    }

    public static byte[] encode(GraveRecord g) {
        if (g.items().size() > MAX_ITEMS) {
            throw new IllegalArgumentException("too many items: " + g.items().size());
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            boolean extra = !g.tier().isEmpty() || g.killer() != null;
            out.writeByte(extra ? FORMAT_EXTRA : FORMAT);
            if (extra) {
                out.writeUTF(g.tier());
                out.writeBoolean(g.killer() != null);
                if (g.killer() != null) {
                    uuid(out, g.killer());
                }
            }
            uuid(out, g.id());
            uuid(out, g.owner());
            out.writeUTF(g.ownerName());
            uuid(out, g.world());
            out.writeInt(g.x());
            out.writeInt(g.y());
            out.writeInt(g.z());
            out.writeLong(g.createdAt());
            out.writeInt(g.xp());
            out.writeShort(g.items().size());
            for (byte[] item : g.items()) {
                out.writeInt(item.length);
                out.write(item);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** @throws IllegalArgumentException when the data is damaged or from a newer format */
    public static GraveRecord decode(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int format = in.readUnsignedByte();
            if (format != FORMAT && format != FORMAT_EXTRA) {
                throw new IllegalArgumentException("unknown grave format " + format);
            }
            String tier = format == FORMAT_EXTRA ? in.readUTF() : "";
            UUID killer = format == FORMAT_EXTRA && in.readBoolean() ? uuid(in) : null;
            UUID id = uuid(in);
            UUID owner = uuid(in);
            String name = in.readUTF();
            UUID world = uuid(in);
            int x = in.readInt();
            int y = in.readInt();
            int z = in.readInt();
            long created = in.readLong();
            int xp = in.readInt();
            int count = in.readUnsignedShort();
            if (count > MAX_ITEMS || xp < 0) {
                throw new IllegalArgumentException("damaged grave data");
            }
            List<byte[]> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                int length = in.readInt();
                if (length <= 0 || length > in.available()) {
                    throw new IllegalArgumentException("damaged grave data");
                }
                items.add(in.readNBytes(length));
            }
            if (in.available() > 0) {
                throw new IllegalArgumentException("trailing data in grave");
            }
            return new GraveRecord(id, owner, name, world, x, y, z, created, xp, List.copyOf(items), tier, killer);
        } catch (IOException e) {
            throw new IllegalArgumentException("damaged grave data", e);
        }
    }

    private static void uuid(DataOutputStream out, UUID u) throws IOException {
        out.writeLong(u.getMostSignificantBits());
        out.writeLong(u.getLeastSignificantBits());
    }

    private static UUID uuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }
}
