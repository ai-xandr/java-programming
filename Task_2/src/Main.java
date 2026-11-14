import java.util.*;

public class Main {
    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            DatabaseEngine engine = new DatabaseEngine("data");
            QueryParser parser = new QueryParser();
            if (engine.isEmpty()) initDemoData(engine, parser);
            System.out.println("Mini-DBMS. Enter SQL, BENCHMARK; or exit. One query per line.");
            while (true) {
                System.out.print("SQL> ");
                if (!sc.hasNextLine()) break;
                String sql = sc.nextLine().trim();
                if (sql.equalsIgnoreCase("exit") || sql.equalsIgnoreCase("quit")) break;
                if (sql.isEmpty()) continue;
                try {
                    DatabaseEngine.QueryResult res = engine.execute(parser.parse(sql));
                    if (res.message != null) System.out.println(res.message);
                    else {
                        printTable(res.columns, res.records);
                        System.out.println(res.usedIndex ? "[Index search]" : "[Full table scan]");
                    }
                } catch (RuntimeException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
            engine.saveState();
        } catch (RuntimeException e) {
            System.err.println("Database error: " + e.getMessage());
        }
    }

    private static void initDemoData(DatabaseEngine engine, QueryParser parser) {
        String[] queries = {
                "CREATE TABLE students (id INT PRIMARY KEY, name STRING, gpa DOUBLE, is_active BOOL)",
                "INSERT INTO students VALUES (1, 'Ivan Ivanov', 4.5, true)",
                "INSERT INTO students VALUES (2, 'Petr Petrov', 3.8, true)",
                "INSERT INTO students VALUES (3, 'Anna Sidorova', 4.9, false)",
                "CREATE TABLE grades (id INT PRIMARY KEY, student_id INT, course STRING, score INT)",
                "INSERT INTO grades VALUES (101, 1, 'Java Programming', 10)",
                "INSERT INTO grades VALUES (102, 1, 'Algorithms', 9)",
                "INSERT INTO grades VALUES (103, 2, 'Java Programming', 7)",
                "INSERT INTO grades VALUES (104, 3, 'Databases', 10)",
                "CREATE INDEX idx_student_id ON grades (student_id)"
        };
        for (String sql : queries) engine.execute(parser.parse(sql));
    }

    private static void printTable(List<String> cols, List<Record> records) {
        int[] widths = new int[cols.size()];
        for (int i = 0; i < cols.size(); i++) {
            widths[i] = cols.get(i).length();
            for (Record rec : records) widths[i] = Math.max(widths[i], value(rec.getValue(cols.get(i))).length());
        }
        StringBuilder border = new StringBuilder("+");
        for (int width : widths) {
            for (int j = 0; j < width + 2; j++) border.append('-');
            border.append('+');
        }
        System.out.println(border);
        printRow(cols, widths);
        System.out.println(border);
        for (Record rec : records) {
            List<String> row = new ArrayList<>();
            for (String col : cols) row.add(value(rec.getValue(col)));
            printRow(row, widths);
        }
        System.out.println(border);
        System.out.println("Rows: " + records.size());
    }

    private static String value(Object val) {
        return val == null ? "NULL" : val.toString();
    }

    private static void printRow(List<String> row, int[] widths) {
        System.out.print("|");
        for (int i = 0; i < row.size(); i++) System.out.printf(" %-" + widths[i] + "s |", row.get(i));
        System.out.println();
    }
}
