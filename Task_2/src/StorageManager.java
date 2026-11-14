import java.io.*;
import java.nio.file.*;
import java.util.*;

public class StorageManager {
    private final Path dir;

    public StorageManager(String path) {
        dir = Paths.get(path);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create data directory", e);
        }
    }

    public void saveTable(Table tb, List<Index> indexes) {
        Path tmp = null;
        try {
            tmp = Files.createTempFile(dir, "table-", ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) {
                out.writeObject(tb);
                out.writeObject(new ArrayList<>(indexes));
            }
            Path target = dir.resolve(tb.getName().toLowerCase(Locale.ROOT) + ".db");
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save table " + tb.getName(), e);
        } finally {
            if (tmp != null) try {
                Files.deleteIfExists(tmp);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    public List<Table> loadAllTables(Map<String, List<Index>> indexes) {
        List<Table> tables = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.db")) {
            for (Path file : files) {
                try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
                    Table tb = (Table) in.readObject();
                    List<?> stored = (List<?>) in.readObject();
                    List<Index> list = new ArrayList<>();
                    for (Object obj : stored) {
                        Index idx = (Index) obj;
                        idx.rebuild(tb.getRecords());
                        list.add(idx);
                    }
                    tables.add(tb);
                    indexes.put(tb.getName().toLowerCase(Locale.ROOT), list);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load database", e);
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IllegalStateException("Invalid database file", e);
        }
        return tables;
    }

    public void deleteTableFile(String name) {
        try {
            Files.deleteIfExists(dir.resolve(name.toLowerCase(Locale.ROOT) + ".db"));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete table", e);
        }
    }
}
