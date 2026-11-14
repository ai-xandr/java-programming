import java.util.*;

public class DatabaseEngine {
    private final Map<String, Table> tables = new HashMap<>();
    private final Map<String, List<Index>> indexes = new HashMap<>();
    private final StorageManager storage;

    public DatabaseEngine(String path) {
        storage = new StorageManager(path);
        for (Table tb : storage.loadAllTables(indexes)) tables.put(key(tb.getName()), tb);
    }

    private String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private Table getTable(String name) {
        Table tb = tables.get(key(name));
        if (tb == null) throw new IllegalArgumentException("Unknown table: " + name);
        return tb;
    }

    public boolean isEmpty() {
        return tables.isEmpty();
    }

    public void saveState() {
        for (Table tb : tables.values()) storage.saveTable(tb, indexes.get(key(tb.getName())));
    }

    public QueryResult execute(QueryParser.ParsedQuery q) {
        if (q.type == QueryParser.CommandType.BENCHMARK) return benchmark();
        String name = key(q.tableName);
        if (q.type == QueryParser.CommandType.CREATE_TABLE) {
            if (tables.containsKey(name)) throw new IllegalArgumentException("Table already exists");
            Table tb = new Table(q.tableName, q.createColumns);
            storage.saveTable(tb, Collections.emptyList());
            tables.put(name, tb);
            indexes.put(name, new ArrayList<>());
            return new QueryResult("Table created");
        }
        Table tb = getTable(q.tableName);
        List<Index> list = indexes.get(name);
        if (q.type == QueryParser.CommandType.DROP_TABLE) {
            storage.deleteTableFile(tb.getName());
            tables.remove(name);
            indexes.remove(name);
            return new QueryResult("Table dropped");
        }
        if (q.type == QueryParser.CommandType.CREATE_INDEX) {
            for (List<Index> existing : indexes.values())
                for (Index idx : existing)
                    if (idx.getName().equalsIgnoreCase(q.indexName))
                        throw new IllegalArgumentException("Index already exists");
            Column col = tb.getColumn(q.whereColumn);
            Index idx = new Index(q.indexName, tb.getName(), col.getName());
            idx.rebuild(tb.getRecords());
            list.add(idx);
            storage.saveTable(tb, list);
            return new QueryResult("Index created");
        }
        if (q.type == QueryParser.CommandType.INSERT) {
            List<String> cols = q.insertColumns;
            if (cols.isEmpty()) {
                cols = new ArrayList<>();
                for (Column col : tb.getColumns()) cols.add(col.getName());
            }
            if (cols.size() != q.insertValues.size()) throw new IllegalArgumentException("Wrong value count");
            Record rec = new Record();
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < cols.size(); i++) {
                Column col = tb.getColumn(cols.get(i));
                if (!seen.add(col.getName())) throw new IllegalArgumentException("Duplicate insert column");
                rec.setValue(col.getName(), col.getType().convert(q.insertValues.get(i)));
            }
            tb.insert(rec);
            for (Index idx : list) idx.addRecord(rec);
            storage.saveTable(tb, list);
            return new QueryResult("Inserted: 1");
        }
        String whereCol = null;
        Object whereVal = null;
        if (q.whereColumn != null) {
            Column col = tb.getColumn(q.whereColumn);
            whereCol = col.getName();
            whereVal = col.getType().convert(q.whereValue);
        }
        if (q.type == QueryParser.CommandType.SELECT) {
            List<String> cols = new ArrayList<>();
            if (q.selectColumns.size() == 1 && q.selectColumns.get(0).equals("*"))
                for (Column col : tb.getColumns()) cols.add(col.getName());
            else for (String col : q.selectColumns) cols.add(tb.getColumn(col).getName());
            if (whereCol != null) for (Index idx : list)
                if (idx.getColumnName().equals(whereCol)) return new QueryResult(cols, idx.search(whereVal), true);
            return new QueryResult(cols, tb.fullScanSelect(whereCol, whereVal), false);
        }
        int count;
        if (q.type == QueryParser.CommandType.UPDATE) {
            Column col = tb.getColumn(q.setColumn);
            count = tb.update(col.getName(), col.getType().convert(q.setValue), whereCol, whereVal);
        } else count = tb.delete(whereCol, whereVal);
        for (Index idx : list) idx.rebuild(tb.getRecords());
        storage.saveTable(tb, list);
        return new QueryResult("Affected rows: " + count);
    }

    private QueryResult benchmark() {
        Table tb = new Table("bench_test", Arrays.asList(new Column("id", DataType.INT, true),
                new Column("code", DataType.STRING, false), new Column("val", DataType.DOUBLE, false)));
        Random rnd = new Random(42);
        for (int i = 0; i < 50000; i++) {
            Record rec = new Record();
            rec.setValue("id", i);
            rec.setValue("code", "CODE_" + rnd.nextInt(5000));
            rec.setValue("val", rnd.nextDouble());
            tb.insert(rec);
        }
        Index idx = new Index("idx_bench", tb.getName(), "code");
        idx.rebuild(tb.getRecords());
        for (int i = 0; i < 100; i++) {
            tb.fullScanSelect("code", "CODE_" + i);
            idx.search("CODE_" + i);
        }
        long full = 0, indexed = 0;
        int foundFull = 0, foundIdx = 0;
        for (int i = 0; i < 200; i++) {
            String val = "CODE_" + i;
            long start = System.nanoTime();
            foundFull += tb.fullScanSelect("code", val).size();
            full += System.nanoTime() - start;
            start = System.nanoTime();
            foundIdx += idx.search(val).size();
            indexed += System.nanoTime() - start;
        }
        if (foundFull != foundIdx) throw new IllegalStateException("Index result mismatch");
        return new QueryResult(String.format(Locale.ROOT,
                "50 000 rows, 200 queries, average time:%nFull scan: %.6f ms%nIndex: %.6f ms%nSpeedup: %.1fx%nMatched rows (total): %d",
                full / 200e6, indexed / 200e6, (double) full / Math.max(1, indexed), foundFull));
    }

    public static class QueryResult {
        public final String message;
        public final List<String> columns;
        public final List<Record> records;
        public final boolean usedIndex;

        public QueryResult(String message) {
            this.message = message;
            columns = null;
            records = null;
            usedIndex = false;
        }

        public QueryResult(List<String> columns, List<Record> records, boolean usedIndex) {
            message = null;
            this.columns = columns;
            this.records = records;
            this.usedIndex = usedIndex;
        }
    }
}
