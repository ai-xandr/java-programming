import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

public class Bank {
    private final Map<Integer, Account> accounts = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<Transaction> auditLog = new ConcurrentLinkedQueue<>();

    private final AtomicLong totalTransactionsCount = new AtomicLong(0);
    private final AtomicLong successfulTransactionsCount = new AtomicLong(0);
    private final AtomicLong failedTransactionsCount = new AtomicLong(0);

    public void createAccount(int id, long initialBalance) {
        if (accounts.containsKey(id)) {
            throw new IllegalArgumentException("Счет с ID " + id + " уже существует");
        }
        accounts.put(id, new Account(id, initialBalance));
    }

    public boolean transfer(int fromId, int toId, long amount) {
        totalTransactionsCount.incrementAndGet();

        if (amount <= 0) {
            auditLog.add(new Transaction(System.currentTimeMillis(), fromId, toId, amount, "REJECTED_INVALID_AMOUNT"));
            failedTransactionsCount.incrementAndGet();
            return false;
        }

        if (fromId == toId) {
            auditLog.add(new Transaction(System.currentTimeMillis(), fromId, toId, amount, "REJECTED_SAME_ACCOUNT"));
            failedTransactionsCount.incrementAndGet();
            return false;
        }

        Account accFrom = accounts.get(fromId);
        Account accTo = accounts.get(toId);

        if (accFrom == null || accTo == null) {
            auditLog.add(new Transaction(System.currentTimeMillis(), fromId, toId, amount, "REJECTED_ACCOUNT_NOT_FOUND"));
            failedTransactionsCount.incrementAndGet();
            return false;
        }

        // Защита от Deadlock (Lock Ordering): блокировка строго в порядке возрастания ID счетов
        Account firstLock = accFrom.getId() < accTo.getId() ? accFrom : accTo;
        Account secondLock = accFrom.getId() < accTo.getId() ? accTo : accFrom;

        firstLock.getLock().lock();
        try {
            secondLock.getLock().lock();
            try {
                if (accFrom.getBalance() < amount) {
                    auditLog.add(new Transaction(System.currentTimeMillis(), fromId, toId, amount, "INSUFFICIENT_FUNDS"));
                    failedTransactionsCount.incrementAndGet();
                    return false;
                }

                accFrom.withdrawUnchecked(amount);
                accTo.depositUnchecked(amount);

                auditLog.add(new Transaction(System.currentTimeMillis(), fromId, toId, amount, "SUCCESS"));
                successfulTransactionsCount.incrementAndGet();
                return true;

            } finally {
                secondLock.getLock().unlock();
            }
        } finally {
            firstLock.getLock().unlock();
        }
    }

    // Блокировка всех счетов по порядку для снятия точной непротиворечивой итоговой суммы
    public long getTotalBalance() {
        List<Account> sortedAccounts = new ArrayList<>(accounts.values());
        sortedAccounts.sort(Comparator.comparingInt(Account::getId));

        for (Account acc : sortedAccounts) {
            acc.getLock().lock();
        }

        try {
            long total = 0;
            for (Account acc : sortedAccounts) {
                total += acc.getBalance();
            }
            return total;
        } finally {
            for (int i = sortedAccounts.size() - 1; i >= 0; i--) {
                sortedAccounts.get(i).getLock().unlock();
            }
        }
    }

    public ConcurrentLinkedQueue<Transaction> getAuditLog() {
        return auditLog;
    }

    public long getTotalTransactionsCount() {
        return totalTransactionsCount.get();
    }

    public long getSuccessfulTransactionsCount() {
        return successfulTransactionsCount.get();
    }

    public long getFailedTransactionsCount() {
        return failedTransactionsCount.get();
    }
}
