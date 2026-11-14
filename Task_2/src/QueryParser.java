import java.util.*;
import java.util.regex.*;

public class QueryParser {
    public enum CommandType {CREATE_TABLE, DROP_TABLE, CREATE_INDEX, INSERT, SELECT, UPDATE, DELETE, BENCHMARK}

    public static class ParsedQuery {
        public CommandType type;
        public String tableName, indexName, setColumn, setValue, whereColumn, whereValue;
        public List<Column> createColumns = new ArrayList<>();
        public List<String> insertColumns = new ArrayList<>(), insertValues = new ArrayList<>(), selectColumns = new ArrayList<>();
    }

    private static final String ID = "[a-zA-Z_][a-zA-Z_0-9]*";

    public ParsedQuery parse(String sql) {
        if (sql == null) throw new IllegalArgumentException("Empty query");
        sql = sql.trim().replaceFirst(";\\s*$", "");
        ParsedQuery q = new ParsedQuery();
        Matcher m;
        if ((m = match("CREATE\\s+TABLE\\s+(" + ID + ")\\s*\\((.*)\\)", sql)) != null) {
            q.type = CommandType.CREATE_TABLE;
            q.tableName = m.group(1);
            for (String def : split(m.group(2), ',')) {
                Matcher c = match("(" + ID + ")\\s+(" + ID + ")(\\s+PRIMARY\\s+KEY)?", def);
                if (c == null) throw new IllegalArgumentException("Invalid column: " + def);
                q.createColumns.add(new Column(c.group(1), DataType.parse(c.group(2)), c.group(3) != null));
            }
        } else if ((m = match("DROP\\s+TABLE\\s+(" + ID + ")", sql)) != null) {
            q.type = CommandType.DROP_TABLE;
            q.tableName = m.group(1);
        } else if ((m = match("CREATE\\s+INDEX\\s+(" + ID + ")\\s+ON\\s+(" + ID + ")\\s*\\(\\s*(" + ID + ")\\s*\\)", sql)) != null) {
            q.type = CommandType.CREATE_INDEX;
            q.indexName = m.group(1);
            q.tableName = m.group(2);
            q.whereColumn = m.group(3);
        } else if ((m = match("INSERT\\s+INTO\\s+(" + ID + ")\\s*(?:\\(([^)]*)\\))?\\s+VALUES\\s*\\((.*)\\)", sql)) != null) {
            q.type = CommandType.INSERT;
            q.tableName = m.group(1);
            if (m.group(2) != null) q.insertColumns = split(m.group(2), ',');
            q.insertValues = split(m.group(3), ',');
        } else if ((m = match("SELECT\\s+(.+?)\\s+FROM\\s+(" + ID + ")(?:\\s+WHERE\\s+(.+))?", sql)) != null) {
            q.type = CommandType.SELECT;
            q.selectColumns = split(m.group(1), ',');
            q.tableName = m.group(2);
            where(m.group(3), q);
        } else if ((m = match("UPDATE\\s+(" + ID + ")\\s+SET\\s+(.+)", sql)) != null) {
            q.type = CommandType.UPDATE;
            q.tableName = m.group(1);
            String rest = m.group(2);
            int pos = keyword(rest, " WHERE ");
            List<String> set = split(pos < 0 ? rest : rest.substring(0, pos), '=');
            if (set.size() != 2) throw new IllegalArgumentException("Expected SET column = value");
            q.setColumn = set.get(0);
            q.setValue = set.get(1);
            if (pos >= 0) where(rest.substring(pos + 7), q);
        } else if ((m = match("DELETE\\s+FROM\\s+(" + ID + ")(?:\\s+WHERE\\s+(.+))?", sql)) != null) {
            q.type = CommandType.DELETE;
            q.tableName = m.group(1);
            where(m.group(2), q);
        } else if (sql.equalsIgnoreCase("BENCHMARK")) q.type = CommandType.BENCHMARK;
        else throw new IllegalArgumentException("Invalid or unsupported SQL");
        return q;
    }

    private Matcher match(String pattern, String text) {
        Matcher m = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(text);
        return m.matches() ? m : null;
    }

    private void where(String text, ParsedQuery q) {
        if (text == null) return;
        List<String> parts = split(text, '=');
        if (parts.size() != 2 || !parts.get(0).matches(ID))
            throw new IllegalArgumentException("Expected WHERE column = value");
        q.whereColumn = parts.get(0);
        q.whereValue = parts.get(1);
    }

    private int keyword(String text, String word) {
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    if (i + 1 < text.length() && text.charAt(i + 1) == quote) i++;
                    else quote = 0;
                }
            } else if (c == '\'' || c == '"') quote = c;
            else if (text.regionMatches(true, i, word, 0, word.length())) return i;
        }
        return -1;
    }

    private List<String> split(String text, char sep) {
        List<String> parts = new ArrayList<>();
        char quote = 0;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    if (i + 1 < text.length() && text.charAt(i + 1) == quote) i++;
                    else quote = 0;
                }
            } else if (c == '\'' || c == '"') quote = c;
            else if (c == sep) {
                parts.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        if (quote != 0) throw new IllegalArgumentException("Unclosed quote");
        parts.add(text.substring(start).trim());
        for (String part : parts) if (part.isEmpty()) throw new IllegalArgumentException("Empty value");
        return parts;
    }
}
