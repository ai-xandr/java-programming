import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

public class Record implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<String, Object> values = new LinkedHashMap<>();

    public Object getValue(String col) {
        return values.get(col);
    }

    public void setValue(String col, Object val) {
        values.put(col, val);
    }
}
