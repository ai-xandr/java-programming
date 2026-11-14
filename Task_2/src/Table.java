import java.io.Serializable;
import java.util.*;

public class Table implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final List<Column> columns;
    private final List<Record> records = new ArrayList<>();
    private final Set<Object> keys = new HashSet<>();
    private String pk;

    public Table(String name, List<Column> columns) {
        if (columns.isEmpty()) throw new IllegalArgumentException("Table needs columns");
        this.name = name;
        this.columns = new ArrayList<>(columns);
        Set<String> names = new HashSet<>();
        for (Column col : columns) {
            if (!names.add(col.getName().toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Duplicate column: " + col.getName());
            if (col.isPrimaryKey()) {
                if (pk != null) throw new IllegalArgumentException("Only one primary key is supported");
                pk = col.getName();
            }
        }
    }

    public String getName() {
        return name;
    }

    public List<Column> getColumns() {
        return Collections.unmodifiableList(columns);
    }

    public List<Record> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public Column getColumn(String name) {
        for (Column col : columns) if (col.getName().equalsIgnoreCase(name)) return col;
        throw new IllegalArgumentException("Unknown column: " + name);
    }

    public void insert(Record rec) {
        if (pk != null) {
            Object val = rec.getValue(pk);
            if (val == null || !keys.add(val)) throw new IllegalArgumentException("Null or duplicate primary key");
        }
        records.add(rec);
    }

    public List<Record> fullScanSelect(String col, Object val) {
        List<Record> res = new ArrayList<>();
        for (Record rec : records)
            if (col == null || (val != null && val.equals(rec.getValue(col)))) res.add(rec);
        return res;
    }

    public int delete(String col, Object val) {
        List<Record> found = fullScanSelect(col, val);
        Set<Record> removed = new HashSet<>(found);
        records.removeIf(removed::contains);
        if (pk != null) for (Record rec : found) keys.remove(rec.getValue(pk));
        return found.size();
    }

    public int update(String col, Object val, String whereCol, Object whereVal) {
        List<Record> found = fullScanSelect(whereCol, whereVal);
        if (col.equals(pk) && !found.isEmpty()) {
            if (val == null || found.size() > 1 ||
                    (keys.contains(val) && !val.equals(found.get(0).getValue(pk))))
                throw new IllegalArgumentException("Null or duplicate primary key");
            keys.remove(found.get(0).getValue(pk));
            keys.add(val);
        }
        for (Record rec : found) rec.setValue(col, val);
        return found.size();
    }
}
