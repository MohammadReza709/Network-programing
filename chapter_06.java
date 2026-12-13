import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Assignment 06 - Java Multi-Client Task Simulator
 * Simulates 20 clients using a fixed thread pool.
 */
public class MultiClientTaskSimulator {
    private static final int CLIENT_COUNT = 20;
    private static final int POOL_SIZE = 4;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    // AtomicInteger makes increments thread-safe.
    private static final AtomicInteger completedClients = new AtomicInteger(0);

    // A concurrent set safely tracks client IDs across worker threads.
    private static final Set<Integer> activeClients =
            ConcurrentHashMap.newKeySet();

    private static String timestamp() {
        return LocalTime.now().format(TIME_FORMAT);
    }

    static class ClientTask implements Runnable {
        private final int clientId;

        ClientTask(int clientId) {
            this.clientId = clientId;
        }

        @Override
        public void run() {
            String workerName = Thread.currentThread().getName();
            activeClients.add(clientId);
            System.out.printf("[%s] START  Client-%02d | Worker: %s | Active: %s%n",
                    timestamp(), clientId, workerName, activeClients);

            try {
                // Simulate work taking between 400 and 1000 milliseconds.
                long workTime = 400L + (clientId % 4) * 200L;
                Thread.sleep(workTime);
                System.out.printf("[%s] WORK   Client-%02d | Worker: %s | %d ms%n",
                        timestamp(), clientId, workerName, workTime);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                System.out.printf("[%s] CANCEL Client-%02d | Worker: %s%n",
                        timestamp(), clientId, workerName);
                return;
            } finally {
                activeClients.remove(clientId);
            }

            int total = completedClients.incrementAndGet();
            System.out.printf("[%s] DONE   Client-%02d | Completed: %d/%d | Active clients: %d%n",
                    timestamp(), clientId, total, CLIENT_COUNT, activeClients.size());
        }
    }

    public static void main(String[] args) {
        System.out.println("===============================================");
        System.out.println("       JAVA MULTI-CLIENT TASK SIMULATOR        ");
        System.out.println("===============================================");
        System.out.println("Clients to simulate : " + CLIENT_COUNT);
        System.out.println("Fixed pool size     : " + POOL_SIZE);
        System.out.println("Started at          : " + timestamp());
        System.out.println("-----------------------------------------------");

        ExecutorService pool = Executors.newFixedThreadPool(POOL_SIZE);

        for (int id = 1; id <= CLIENT_COUNT; id++) {
            pool.submit(new ClientTask(id));
        }

        // Stop accepting new tasks, then wait for submitted tasks to finish.
        pool.shutdown();
        try {
            if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                System.out.println("Timeout reached. Cancelling unfinished tasks...");
                pool.shutdownNow();
                if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                    System.err.println("Some tasks did not terminate.");
                }
            }
        } catch (InterruptedException ex) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            System.err.println("Main thread was interrupted during shutdown.");
        }

        System.out.println("-----------------------------------------------");
        System.out.println("Final completed clients : " + completedClients.get());
        System.out.println("Remaining active clients: " + activeClients.size());
        System.out.println("Executor terminated    : " + pool.isTerminated());
        System.out.println("Finished at            : " + timestamp());
        System.out.println("===============================================");
    }
}
