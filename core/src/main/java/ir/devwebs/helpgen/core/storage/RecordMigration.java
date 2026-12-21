package ir.devwebs.helpgen.core.storage;

import ir.devwebs.helpgen.api.platform.RecordStore;

import java.util.*;

/**
 * <------------------------------------------------------------------------>
 * | Idempotent copy between two quiescent storage providers.               |
 * >------------------------------------------------------------------------<
 */
public final class RecordMigration {
    /**
     * <------------------------------------------------------------------------>
     * | Prevent instantiation of the RecordMigration utility class.            |
     * >------------------------------------------------------------------------<
     */
    private RecordMigration() {}

    /**
     * <------------------------------------------------------------------------>
     * | Reject conflicting records before the first write, then verify every   |
     * | copied payload.                                                        |
     * >------------------------------------------------------------------------<
     */
    public static int copy(RecordStore source, RecordStore target) throws Exception {
        Set<UUID> ids = source.ids();
        for (UUID id : ids) {
            String old = target.read(id);
            if (!old.isEmpty() && !old.equals(source.read(id)))
                throw new IllegalStateException("Conflicting target record " + id);
        }
        for (UUID id : ids) {
            String data = source.read(id);
            if (target.read(id).isEmpty()) target.write(id, data);
            if (!data.equals(target.read(id)))
                throw new IllegalStateException("Verification failed for " + id);
        }
        return ids.size();
    }
}
