import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Transaction {
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
                             .withZone(ZoneId.systemDefault());

    private final long timestamp;
    private final int fromAccountId;
    private final int toAccountId;
    private final long amount;
    private final String status;

    public Transaction(long timestamp, int fromAccountId, int toAccountId, long amount, String status) {
        this.timestamp = timestamp;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.status = status;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public int getFromAccountId() {
        return fromAccountId;
    }

    public int getToAccountId() {
        return toAccountId;
    }

    public long getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        String formattedTime = FORMATTER.format(Instant.ofEpochMilli(timestamp));
        return String.format("[%s] Перевод %d -> %d: %d руб. | Статус: %s",
                formattedTime, fromAccountId, toAccountId, amount, status);
    }
}
