import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

// Prevents two GUI windows from writing stale arrays to the same data directory.
final class DemoLock implements AutoCloseable {
    private final FileChannel channel;
    private final FileLock lock;

    DemoLock() throws IOException {
        channel = FileChannel.open(Path.of(".bowie-session.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = channel.tryLock();
            if (lock == null) { throw new IOException("This demo data folder is already open."); }
        } catch (IOException | OverlappingFileLockException exception) {
            channel.close();
            throw new IOException("This demo data folder is already open or unavailable.", exception);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            lock.release();
        } finally {
            channel.close();
        }
    }
}
