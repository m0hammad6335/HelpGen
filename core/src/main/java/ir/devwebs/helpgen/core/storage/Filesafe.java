package ir.devwebs.helpgen.core.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * <------------------------------------------------------------------------>
 * | Replace complete records only, even when a write fails halfway         |
 * | through.                                                               |
 * >------------------------------------------------------------------------<
 */
public final class Filesafe {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the Filesafe utility class.                   |
     * >------------------------------------------------------------------------<
     */
    private Filesafe() {}

    /**
     * <------------------------------------------------------------------------>
     * | Write next to the destination to allow a same-volume atomic rename.    |
     * >------------------------------------------------------------------------<
     */
    public static void save(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "hg-", ".tmp");
        try {
            Files.write(temp, content.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(
                        temp,
                        path,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
