import java.util.Random;

public class BankWorker implements Runnable {
    private final Bank bank;
    private final int accountsCount;
    private final int operationsCount;

    public BankWorker(Bank bank, int accountsCount, int operationsCount) {
        this.bank = bank;
        this.accountsCount = accountsCount;
        this.operationsCount = operationsCount;
    }

    @Override
    public void run() {
        Random random = new Random();
        for (int i = 0; i < operationsCount; i++) {
            int fromId = random.nextInt(accountsCount) + 1;
            int toId = random.nextInt(accountsCount) + 1;
            long amount = random.nextInt(500) + 1;

            bank.transfer(fromId, toId, amount);

            if (i % 500 == 0) {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}
