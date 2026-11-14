import java.time.LocalDate;
import java.util.Locale;

public enum DataType {
    INT, DOUBLE, STRING, DATE, BOOLEAN;

    public static DataType parse(String str) {
        switch (str.trim().toUpperCase(Locale.ROOT)) {
            case "INTEGER":
                return INT;
            case "FLOAT":
                return DOUBLE;
            case "VARCHAR":
            case "TEXT":
                return STRING;
            case "BOOL":
                return BOOLEAN;
            default:
                return valueOf(str.trim().toUpperCase(Locale.ROOT));
        }
    }

    public Object convert(String val) {
        val = val.trim();
        if (val.equalsIgnoreCase("null")) return null;
        if (val.length() >= 2 && ((val.startsWith("'") && val.endsWith("'")) ||
                (val.startsWith("\"") && val.endsWith("\"")))) {
            char quote = val.charAt(0);
            val = val.substring(1, val.length() - 1).replace("" + quote + quote, "" + quote);
        }
        switch (this) {
            case INT:
                return Integer.valueOf(val);
            case DOUBLE:
                double num = Double.parseDouble(val);
                if (!Double.isFinite(num)) throw new IllegalArgumentException("Expected finite number");
                return num;
            case DATE:
                return LocalDate.parse(val);
            case BOOLEAN:
                if (!val.equalsIgnoreCase("true") && !val.equalsIgnoreCase("false"))
                    throw new IllegalArgumentException("Expected true or false");
                return Boolean.valueOf(val);
            default:
                return val;
        }
    }
}
