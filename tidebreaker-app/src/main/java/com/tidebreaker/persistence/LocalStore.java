package com.tidebreaker.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import com.tidebreaker.api.SeedCatalog;
import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

/** One journal and its original seed, replaced together after each successful operation. */

/**
 * Design pattern: Layered Architecture.
 * Purpose: LocalStore provides the local infrastructure adapter used to persist runtime application data.
 * Usage: Keep file-system serialization here instead of in domain or presentation classes.
 */
public final class LocalStore implements AutoCloseable {
    /** Reads and writes the JSON files: the saved state and the seed catalogue. */
    public static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).setPrettyPrinting().create();

    /** A successful state change: what was asked (input), when, and the ID it produced or affected. */
    public record Operation(String kind, String id, String at, JsonObject input) { }
    public record State(int version, SeedCatalog seed, List<Operation> operations) {
        public State(SeedCatalog seed, List<Operation> operations) {
            this(1, seed, List.copyOf(operations));
        }
    }

    private final Path file;
    private final FileChannel lockChannel;
    private final FileLock lock;

    public LocalStore(Path directory) throws IOException {
        Files.createDirectories(directory);
        file = directory.resolve("state.json");
        lockChannel = FileChannel.open(directory.resolve("server.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = lockChannel.tryLock();
            if (lock == null) throw new IOException("Another process is using " + directory);
        } catch (IOException | RuntimeException e) {
            lockChannel.close();
            if (e instanceof OverlappingFileLockException) {
                throw new IOException("Another process is using " + directory, e);
            }
            throw e;
        }
    }

    public State read() throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            State state = JSON.fromJson(reader, State.class);
            if (state == null || state.version() != 1 || state.seed() == null || state.operations() == null) {
                throw new IllegalArgumentException("Missing seed or journal, or unsupported format version");
            }
            state.seed().validateIds();
            return state;
        } catch (NoSuchFileException e) {
            return null;
        } catch (RuntimeException e) {
            throw new IOException("Invalid local state in " + file + ". Use --reset-data to replace it.", e);
        }
    }

    public void save(State state) throws IOException {
        Path temp = Files.createTempFile(file.getParent(), "state-", ".tmp");
        try {
            ByteBuffer contents = StandardCharsets.UTF_8.encode(JSON.toJson(state));
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                while (contents.hasRemaining()) channel.write(contents);
                channel.force(true);
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Override public void close() throws IOException {
        try {
            lock.release();
        } finally {
            lockChannel.close();
        }
    }
}
