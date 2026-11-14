import java.io.Serializable;
import java.util.*;

public class Index implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final String tableName;
    private final String columnName;
    private final Map<Object, List<Record>> data = new HashMap<>();

    public Index(String name, String tableName, String columnName) {
        this.name = name;
        this.tableName = tableName;
        this.columnName = columnName;
    }

    public String getName() {
        return name;
    }

    public String getTableName() {
        return tableName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void addRecord(Record rec) {
        Object val = rec.getValue(columnName);
        if (val != null) data.computeIfAbsent(val, k -> new ArrayList<>()).add(rec);
    }

    public List<Record> search(Object val) {
        return new ArrayList<>(data.getOrDefault(val, Collections.emptyList()));
    }

    public void rebuild(List<Record> records) {
        data.clear();
        for (Record rec : records) addRecord(rec);
    }
}
