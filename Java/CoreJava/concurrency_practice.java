// ===============================================
// ADVANCED CONCURRENCY & MULTITHREADING PRACTICE
// ===============================================

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;

// ===============================================
// 1. PRODUCER-CONSUMER PATTERN
// ===============================================

class ProducerConsumerDemo {
    
    // Using BlockingQueue (thread-safe)
    static class Task {
        private final int id;
        private final String data;
        
        Task(int id, String data) {
            this.id = id;
            this.data = data;
        }
        
        @Override
        public String toString() {
            return "Task[id=" + id + ", data=" + data + "]";
        }
    }
    
    static class Producer implements Runnable {
        private final BlockingQueue<Task> queue;
        private final int taskCount;
        
        Producer(BlockingQueue<Task> queue, int taskCount) {
            this.queue = queue;
            this.taskCount = taskCount;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 0; i < taskCount; i++) {
                    Task task = new Task(i, "Data-" + i);
                    queue.put(task); // Blocks if queue is full
                    System.out.println("Produced: " + task);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    static class Consumer implements Runnable {
        private final BlockingQueue<Task> queue;
        private final int consumeCount;
        
        Consumer(BlockingQueue<Task> queue, int consumeCount) {
            this.queue = queue;
            this.consumeCount = consumeCount;
        }
        
        @Override
        public void run() {
            try {
                for (int i = 0; i < consumeCount; i++) {
                    Task task = queue.take(); // Blocks if queue is empty
                    System.out.println("Consumed: " + task + " by " + 
                        Thread.currentThread().getName());
                    Thread.sleep(150);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    public static void demo() throws InterruptedException {
        BlockingQueue<Task> queue = new ArrayBlockingQueue<>(10);
        
        Thread producer = new Thread(new Producer(queue, 20), "Producer");
        Thread consumer1 = new Thread(new Consumer(queue, 10), "Consumer-1");
        Thread consumer2 = new Thread(new Consumer(queue, 10), "Consumer-2");
        
        producer.start();
        consumer1.start();
        consumer2.start();
        
        producer.join();
        consumer1.join();
        consumer2.join();
    }
}

// ===============================================
// 2. THREAD-SAFE SINGLETON PATTERNS
// ===============================================

// Double-Checked Locking
class DatabaseConnection {
    private static volatile DatabaseConnection instance;
    private final String connectionId;
    
    private DatabaseConnection() {
        this.connectionId = UUID.randomUUID().toString();
        // Simulate expensive initialization
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnection.class) {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }
    
    public String getConnectionId() {
        return connectionId;
    }
}

// Bill Pugh Singleton (Lazy + Thread-Safe)
class ConfigurationManager {
    private final Map<String, String> config = new HashMap<>();
    
    private ConfigurationManager() {
        config.put("db.url", "jdbc:mysql://localhost:3306");
        config.put("app.name", "MyApp");
    }
    
    private static class Holder {
        private static final ConfigurationManager INSTANCE = new ConfigurationManager();
    }
    
    public static ConfigurationManager getInstance() {
        return Holder.INSTANCE;
    }
    
    public String getConfig(String key) {
        return config.get(key);
    }
}

// Enum Singleton (Best approach)
enum CacheManager {
    INSTANCE;
    
    private final ConcurrentHashMap<String, Object> cache = new ConcurrentHashMap<>();
    
    public void put(String key, Object value) {
        cache.put(key, value);
    }
    
    public Object get(String key) {
        return cache.get(key);
    }
}

// ===============================================
// 3. COMPLETABLE FUTURE PATTERNS
// ===============================================

class AsyncOperations {
    
    // Chaining async operations
    public CompletableFuture<String> fetchUserProfile(String userId) {
        return CompletableFuture.supplyAsync(() -> {
            // Simulate API call
            sleep(100);
            return "User-" + userId;
        });
    }
    
    public CompletableFuture<List<String>> fetchUserOrders(String username) {
        return CompletableFuture.supplyAsync(() -> {
            sleep(150);
            return List.of("Order1", "Order2", "Order3");
        });
    }
    
    public CompletableFuture<Map<String, Object>> fetchUserRecommendations(String username) {
        return CompletableFuture.supplyAsync(() -> {
            sleep(200);
            return Map.of("recommended", List.of("Product1", "Product2"));
        });
    }
    
    // Combining multiple async operations
    public CompletableFuture<String> getUserDashboard(String userId) {
        CompletableFuture<String> profileFuture = fetchUserProfile(userId);
        
        return profileFuture.thenCompose(username -> {
            CompletableFuture<List<String>> ordersFuture = fetchUserOrders(username);
            CompletableFuture<Map<String, Object>> recommendationsFuture = 
                fetchUserRecommendations(username);
            
            return ordersFuture.thenCombine(recommendationsFuture, (orders, recommendations) -> {
                return String.format("Dashboard for %s: Orders=%d, Recommendations=%d",
                    username, orders.size(), recommendations.size());
            });
        });
    }
    
    // Exception handling in CompletableFuture
    public CompletableFuture<String> fetchWithFallback(String url) {
        return CompletableFuture.supplyAsync(() -> {
            if (Math.random() > 0.5) {
                throw new RuntimeException("Service unavailable");
            }
            return "Data from " + url;
        }).exceptionally(ex -> {
            System.err.println("Error: " + ex.getMessage());
            return "Fallback data";
        }).thenApply(String::toUpperCase);
    }
    
    // Run multiple tasks and get first result
    public CompletableFuture<String> getFastestResponse(List<String> urls) {
        CompletableFuture<String>[] futures = urls.stream()
            .map(url -> CompletableFuture.supplyAsync(() -> {
                sleep((int) (Math.random() * 500));
                return "Response from " + url;
            }))
            .toArray(CompletableFuture[]::new);
        
        return CompletableFuture.anyOf(futures)
            .thenApply(result -> (String) result);
    }
    
    private void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

// ===============================================
// 4. SYNCHRONIZATION MECHANISMS
// ===============================================

// Using synchronized keyword
class BankAccount {
    private double balance;
    
    public BankAccount(double initialBalance) {
        this.balance = initialBalance;
    }
    
    public synchronized void deposit(double amount) {
        balance += amount;
        System.out.printf("Deposited %.2f, New balance: %.2f%n", amount, balance);
    }
    
    public synchronized boolean withdraw(double amount) {
        if (balance >= amount) {
            balance -= amount;
            System.out.printf("Withdrawn %.2f, New balance: %.2f%n", amount, balance);
            return true;
        }
        return false;
    }
    
    public synchronized double getBalance() {
        return balance;
    }
}

// Using ReentrantLock
class InventoryManager {
    private final Map<String, Integer> inventory = new HashMap<>();
    private final ReentrantLock lock = new ReentrantLock();
    
    public void addStock(String product, int quantity) {
        lock.lock();
        try {
            inventory.merge(product, quantity, Integer::sum);
            System.out.printf("Added %d units of %s%n", quantity, product);
        } finally {
            lock.unlock();
        }
    }
    
    public boolean removeStock(String product, int quantity) {
        lock.lock();
        try {
            Integer current = inventory.get(product);
            if (current != null && current >= quantity) {
                inventory.put(product, current - quantity);
                System.out.printf("Removed %d units of %s%n", quantity, product);
                return true;
            }
            return false;
        } finally {
            lock.unlock();
        }
    }
    
    // Try lock with timeout
    public boolean tryRemoveStock(String product, int quantity, long timeoutMs) 
        throws InterruptedException {
        
        if (lock.tryLock(timeoutMs, TimeUnit.MILLISECONDS)) {
            try {
                Integer current = inventory.get(product);
                if (current != null && current >= quantity) {
                    inventory.put(product, current - quantity);
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }
        return false; // Couldn't acquire lock
    }
}

// Using ReadWriteLock
class SharedCache {
    private final Map<String, String> cache = new HashMap<>();
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();
    
    public String get(String key) {
        readLock.lock();
        try {
            return cache.get(key);
        } finally {
            readLock.unlock();
        }
    }
    
    public void put(String key, String value) {
        writeLock.lock();
        try {
            cache.put(key, value);
        } finally {
            writeLock.unlock();
        }
    }
    
    public int size() {
        readLock.lock();
        try {
            return cache.size();
        } finally {
            readLock.unlock();
        }
    }
}

// ===============================================
// 5. ATOMIC VARIABLES
// ===============================================

class VisitorCounter {
    private final AtomicLong totalVisitors = new AtomicLong(0);
    private final AtomicInteger activeUsers = new AtomicInteger(0);
    
    public void userEntered() {
        totalVisitors.incrementAndGet();
        activeUsers.incrementAndGet();
    }
    
    public void userLeft() {
        activeUsers.decrementAndGet();
    }
    
    public long getTotalVisitors() {
        return totalVisitors.get();
    }
    
    public int getActiveUsers() {
        return activeUsers.get();
    }
    
    // Compare and set
    public boolean setMaxActiveUsers(int expected, int newValue) {
        return activeUsers.compareAndSet(expected, newValue);
    }
}

// AtomicReference example
class UserSession {
    private final AtomicReference<String> currentUser = new AtomicReference<>();
    
    public boolean login(String username) {
        return currentUser.compareAndSet(null, username);
    }
    
    public boolean logout(String username) {
        return currentUser.compareAndSet(username, null);
    }
    
    public String getCurrentUser() {
        return currentUser.get();
    }
}

// ===============================================
// 6. COUNTDOWN LATCH & CYCLIC BARRIER
// ===============================================

class ServiceOrchestrator {
    
    // CountDownLatch - wait for multiple tasks to complete
    static class ServiceStarter {
        private final int serviceCount;
        
        ServiceStarter(int serviceCount) {
            this.serviceCount = serviceCount;
        }
        
        public void startServices() throws InterruptedException {
            CountDownLatch latch = new CountDownLatch(serviceCount);
            
            for (int i = 0; i < serviceCount; i++) {
                final int serviceId = i;
                new Thread(() -> {
                    try {
                        Thread.sleep((long) (Math.random() * 1000));
                        System.out.println("Service-" + serviceId + " started");
                        latch.countDown();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }
            
            System.out.println("Waiting for all services to start...");
            latch.await();
            System.out.println("All services started! Application ready.");
        }
    }
    
    // CyclicBarrier - synchronize threads at a common point
    static class ParallelProcessor {
        private final int threadCount;
        
        ParallelProcessor(int threadCount) {
            this.threadCount = threadCount;
        }
        
        public void processInPhases() throws InterruptedException {
            CyclicBarrier barrier = new CyclicBarrier(threadCount, () -> {
                System.out.println("--- Phase completed by all threads ---");
            });
            
            for (int i = 0; i < threadCount; i++) {
                final int threadId = i;
                new Thread(() -> {
                    try {
                        for (int phase = 1; phase <= 3; phase++) {
                            System.out.println("Thread-" + threadId + " working on phase " + phase);
                            Thread.sleep((long) (Math.random() * 500));
                            barrier.await(); // Wait for all threads
                        }
                    } catch (InterruptedException | BrokenBarrierException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }
            
            Thread.sleep(5000); // Wait for completion
        }
    }
}

// ===============================================
// 7. VIRTUAL THREADS (Java 21)
// ===============================================

class VirtualThreadsDemo {
    
    // Compare platform vs virtual threads
    public static void comparePlatformVsVirtual() throws InterruptedException {
        int taskCount = 10000;
        
        // Platform threads (limited)
        System.out.println("Platform threads:");
        long start = System.currentTimeMillis();
        try (ExecutorService executor = Executors.newFixedThreadPool(100)) {
            for (int i = 0; i < taskCount; i++) {
                executor.submit(() -> {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }
        System.out.println("Platform threads time: " + 
            (System.currentTimeMillis() - start) + "ms");
        
        // Virtual threads (unlimited)
        System.out.println("\nVirtual threads:");
        start = System.currentTimeMillis();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < taskCount; i++) {
                executor.submit(() -> {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }
        System.out.println("Virtual threads time: " + 
            (System.currentTimeMillis() - start) + "ms");
    }
    
    // Structured concurrency pattern
    public static String fetchUserData(String userId) throws Exception {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> profileFuture = executor.submit(() -> {
                Thread.sleep(100);
                return "Profile for " + userId;
            });
            
            Future<String> preferencesFuture = executor.submit(() -> {
                Thread.sleep(150);
                return "Preferences for " + userId;
            });
            
            Future<String> activityFuture = executor.submit(() -> {
                Thread.sleep(120);
                return "Activity for " + userId;
            });
            
            // All tasks complete when executor closes
            return String.join(" | ", 
                profileFuture.get(), 
                preferencesFuture.get(), 
                activityFuture.get()
            );
        }
    }
}

// ===============================================
// 8. THREAD POOL EXECUTORS
// ===============================================

class CustomThreadPools {
    
    // Fixed thread pool for bounded concurrency
    public static void fixedPoolExample() {
        ExecutorService executor = Executors.newFixedThreadPool(3);
        
        for (int i = 0; i < 10; i++) {
            final int taskId = i;
            executor.submit(() -> {
                System.out.println("Task " + taskId + " executed by " + 
                    Thread.currentThread().getName());
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        executor.shutdown();
    }
    
    // Cached thread pool for short-lived tasks
    public static void cachedPoolExample() {
        ExecutorService executor = Executors.newCachedThreadPool();
        
        for (int i = 0; i < 5; i++) {
            final int taskId = i;
            executor.submit(() -> {
                System.out.println("Quick task " + taskId);
            });
        }
        
        executor.shutdown();
    }
    
    // Scheduled executor for periodic tasks
    public static void scheduledExecutorExample() throws InterruptedException {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
        
        // Schedule one-time task
        scheduler.schedule(() -> {
            System.out.println("Executed after 2 seconds");
        }, 2, TimeUnit.SECONDS);
        
        // Schedule periodic task
        scheduler.scheduleAtFixedRate(() -> {
            System.out.println("Periodic task: " + System.currentTimeMillis());
        }, 0, 1, TimeUnit.SECONDS);
        
        Thread.sleep(5000);
        scheduler.shutdown();
    }
    
    // Custom ThreadPoolExecutor
    public static void customExecutorExample() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
            2,                      // core pool size
            4,                      // max pool size
            60L,                    // keep alive time
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(10),  // work queue
            new ThreadPoolExecutor.CallerRunsPolicy()  // rejection policy
        );
        
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            executor.submit(() -> {
                System.out.println("Task " + taskId + " | Active: " + 
                    executor.getActiveCount() + " | Pool size: " + 
                    executor.getPoolSize());
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        executor.shutdown();
    }
}

// ===============================================
// MAIN DEMO
// ===============================================

public class ConcurrencyPractice {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== CONCURRENCY PRACTICE ===\n");
        
        // 1. Producer-Consumer
        System.out.println("1. PRODUCER-CONSUMER PATTERN:");
        ProducerConsumerDemo.demo();
        
        // 2. Singleton patterns
        System.out.println("\n2. THREAD-SAFE SINGLETON:");
        ExecutorService executor = Executors.newFixedThreadPool(5);
        for (int i = 0; i < 5; i++) {
            executor.submit(() -> {
                DatabaseConnection conn = DatabaseConnection.getInstance();
                System.out.println("Connection ID: " + conn.getConnectionId() + 
                    " by " + Thread.currentThread().getName());
            });
        }
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        // 3. CompletableFuture
        System.out.println("\n3. COMPLETABLEFUTURE:");
        AsyncOperations async = new AsyncOperations();
        String dashboard = async.getUserDashboard("U123").get();
        System.out.println(dashboard);
        
        // 4. Atomic variables
        System.out.println("\n4. ATOMIC VARIABLES:");
        VisitorCounter counter = new VisitorCounter();
        ExecutorService visitors = Executors.newFixedThreadPool(10);
        for (int i = 0; i < 100; i++) {
            visitors.submit(counter::userEntered);
        }
        visitors.shutdown();
        visitors.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("Total visitors: " + counter.getTotalVisitors());
        
        // 5. Virtual threads
        System.out.println("\n5. VIRTUAL THREADS:");
        VirtualThreadsDemo.comparePlatformVsVirtual();
        
        System.out.println("\n=== Practice Complete ===");
    }
}
