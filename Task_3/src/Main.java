import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Симуляция банковских переводов");

        System.out.print("Количество счетов (по умолчанию 10): ");
        String accInput = scanner.nextLine().trim();
        int accountsCount = accInput.isEmpty() ? 10 : Integer.parseInt(accInput);

        System.out.print("Начальный баланс счета (по умолчанию 10000): ");
        String balInput = scanner.nextLine().trim();
        long initialBalance = balInput.isEmpty() ? 10000 : Long.parseLong(balInput);

        System.out.print("Количество потоков (по умолчанию 8): ");
        String threadInput = scanner.nextLine().trim();
        int threadsCount = threadInput.isEmpty() ? 8 : Integer.parseInt(threadInput);

        System.out.print("Попыток перевода на поток (по умолчанию 5000): ");
        String opsInput = scanner.nextLine().trim();
        int opsPerThread = opsInput.isEmpty() ? 5000 : Integer.parseInt(opsInput);

        Bank bank = new Bank();
        for (int i = 1; i <= accountsCount; i++) {
            bank.createAccount(i, initialBalance);
        }

        long initialTotalBalance = bank.getTotalBalance();
        System.out.println("\nОбщий баланс до запуска: " + initialTotalBalance + " руб.");
        System.out.println("Запускаем " + threadsCount + " потоков по " + opsPerThread + " операций.");

        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threadsCount);
        for (int i = 0; i < threadsCount; i++) {
            executor.submit(new BankWorker(bank, accountsCount, opsPerThread));
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.MINUTES)) {
                System.err.println("Потоки не завершились за две минуты.");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            System.err.println("Ожидание завершения потоков прервано.");
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        long endTime = System.currentTimeMillis();
        long finalTotalBalance = bank.getTotalBalance();

        System.out.println("\nРезультаты");
        System.out.println("Время работы: " + (endTime - startTime) + " мс");
        System.out.println("Всего попыток: " + bank.getTotalTransactionsCount());
        System.out.println("Успешных переводов: " + bank.getSuccessfulTransactionsCount());
        System.out.println("Отклонено: " + bank.getFailedTransactionsCount());
        System.out.println("Записей в журнале: " + bank.getAuditLog().size());
        System.out.println("Баланс до переводов: " + initialTotalBalance + " руб.");
        System.out.println("Баланс после переводов: " + finalTotalBalance + " руб.");

        if (initialTotalBalance == finalTotalBalance) {
            System.out.println("Общий баланс сохранился.");
        } else {
            System.err.println("Ошибка: общий баланс изменился.");
        }

        System.out.println("\nПоследние 5 записей журнала:");
        int logSize = bank.getAuditLog().size();
        bank.getAuditLog().stream()
                .skip(Math.max(0, logSize - 5))
                .forEach(tx -> System.out.println("  " + tx));

        scanner.close();
    }
}
