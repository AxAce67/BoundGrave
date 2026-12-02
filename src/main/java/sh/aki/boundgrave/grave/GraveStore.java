package sh.aki.boundgrave.grave;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;

/** One file per grave in plugins/BoundGrave/graves. Written before the items leave the player. */
public final class GraveStore {

    private final Path dir;
    private final Logger log;

    public GraveStore(Path dir, Logger log) {
        this.dir = dir;
        this.log = log;
    }

    public List<GraveRecord> loadAll() throws IOException {
        Files.createDirectories(dir);
        List<GraveRecord> graves = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".grave")).toList()) {
                try {
                    graves.add(GraveCodec.decode(Files.readAllBytes(f)));
                } catch (IOException | IllegalArgumentException e) {
                    Path broken = f.resolveSibling(f.getFileName() + ".broken");
                    Files.move(f, broken, StandardCopyOption.REPLACE_EXISTING);
                    log.severe("Could not read " + f.getFileName() + " (" + e.getMessage() + "), kept as " + broken.getFileName());
                }
            }
        }
        return graves;
    }

    public void save(GraveRecord g) throws IOException {
        Files.createDirectories(dir);
        Path target = file(g.id());
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(tmp, GraveCodec.encode(g));
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void delete(UUID id) throws IOException {
        Files.deleteIfExists(file(id));
    }

    private Path file(UUID id) {
        return dir.resolve(id + ".grave");
    }
}
