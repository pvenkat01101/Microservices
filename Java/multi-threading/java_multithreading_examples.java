import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
import java.util.stream.*;

/**
 * Comprehensive Java Multithreading Examples for Interview
 * Covering Java 8 to Java 21 features
 */

// ============================================
// 1. THREAD LIFECYCLE & BASIC THREAD CREATION
// ============================================
class ThreadLifecycleExample {
    public static void demonstrate() throws InterruptedException {
        // Method 1: Extending Thread
        Thread t1 = new Thread() {
            @Override
            public void run() {
                System.out.println("Thread via extending Thread class");
            }
        };
        
        // Method 2: Implementing Runnable
        Thread t2 = new Thread(() -> {
            System.out.println("Thread via Runnable (Lambda - Java 8)");
        });
        
        // Method 3: Callable with Future (returns value)
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<String> future = executor.submit(() -> {
            Thread.sleep(1000);
            return "Result from Callable";
        });
        
        t1.start();
        t2.start();
        
        System.out.println("Thread States Demo:");
        System.out.println("t1 state: " + t1.getState()); // RUNNABLE or TERMINATED
        
        try {
            String result = future.get(); // Blocking call
            System.out.println(result);
        } catch (ExecutionException e) {
            e.printStackTrace();
        }
        
        executor.shutdown();
    }
}

// ============================================
// 2. SYNCHRONIZED - CRITICAL SECTION
// ============================================
class BankAccount {
    private int balance = 1000;
    
    // Synchronized method - locks on 'this'
    public synchronized void withdraw(int amount) {
        if (balance >= amount) {
            System.out.println(Thread.currentThread().getName() + " withdrawing " + amount);
            balance -= amount;
            System.out.println(Thread.currentThread().getName() + " completed. Balance: " + balance);
        }
    }
    
    // Synchronized block - more granular control
    public void deposit(int amount) {
        synchronized(this) {
            balance += amount;
            System.out.println(Thread.currentThread().getName() + " deposited " + amount + ". Balance: " + balance);
        }
    }
    
    public synchronized int getBalance() {
        return balance;
    }
}

// ============================================
// 3. VOLATILE - VISIBILITY GUARANTEE
// ============================================
class VolatileExample {
    private volatile boolean flag = false;
    private int counter = 0;
    
    public void writer() {
        counter = 42; // Write happens-before volatile write
        flag = true;  // Volatile write - ensures visibility
    }
    
    public void reader() {
        if (flag) { // Volatile read
            System.out.println("Counter: " + counter); // Guaranteed to see 42
        }
    }
    
    // Interview Question: When to use volatile?
    // Answer: Single variable read/write, no compound operations needed
    // Example: status flags, simple state indicators
}

// ============================================
// 4. DEADLOCK EXAMPLE & PREVENTION
// ============================================
class DeadlockDemo {
    private final Object lock1 = new Object();
    private final Object lock2 = new Object();
    
    public void method1() {
        synchronized(lock1) {
            System.out.println(Thread.currentThread().getName() + " acquired lock1");
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            synchronized(lock2) {
                System.out.println(Thread.currentThread().getName() + " acquired lock2");
            }
        }
    }
    
    public void method2() {
        synchronized(lock2) {
            System.out.println(Thread.currentThread().getName() + " acquired lock2");
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            
            synchronized(lock1) {
                System.out.println(Thread.currentThread().getName() + " acquired lock1");
            }
        }
    }
    
    // SOLUTION: Lock ordering
    public void method1Safe() {
        synchronized(lock1) {
            synchronized(lock2) {
                System.out.println("Safe execution");
            }
        }
    }
    
    public void method2Safe() {
        synchronized(lock1) { // Same order as method1Safe
            synchronized(lock2) {
                System.out.println("Safe execution");
            }
        }
    }
}

// ============================================
// 5. REENTRANT LOCK - ADVANCED LOCKING
// ============================================
class ReentrantLockExample {
    private final ReentrantLock lock = new ReentrantLock(true); // fair lock
    private int count = 0;
    
    public void increment() {
        lock.lock();
        try {
            count++;
            System.out.println(Thread.currentThread().getName() + " incremented to " + count);
        } finally {
            lock.unlock(); // Always unlock in finally
        }
    }
    
    // TryLock - non-blocking attempt
    public boolean tryIncrement() {
        if (lock.tryLock()) {
            try {
                count++;
                return true;
            } finally {
                lock.unlock();
            }
        }
        return false;
    }
    
    // TryLock with timeout
    public boolean tryIncrementWithTimeout(long timeout, TimeUnit unit) throws InterruptedException {
        if (lock.tryLock(timeout, unit)) {
            try {
                count++;
                return true;
            } finally {
                lock.unlock();
            }
        }
        return false;
    }
    
    // Interview: Why ReentrantLock over synchronized?
    // 1. tryLock() - avoid blocking
    // 2. lockInterruptibly() - respond to interrupts
    // 3. Fair/unfair policy
    // 4. Multiple condition variables
}

// ============================================
// 6. READ-WRITE LOCK
// ============================================
class ReadWriteLockExample {
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Map<String, String> cache = new HashMap<>();
    
    public String read(String key) {
        rwLock.readLock().lock();
        try {
            Thread.sleep(100); // Simulate read operation
            return cache.get(key);
        } catch (InterruptedException e) {
            return null;
        } finally {
            rwLock.readLock().unlock();
        }
    }
    
    public void write(String key, String value) {
        rwLock.writeLock().lock();
        try {
            Thread.sleep(200); // Simulate write operation
            cache.put(key, value);
        } catch (InterruptedException e) {
        } finally {
            rwLock.writeLock().unlock();
        }
    }
    
    // Multiple readers can read simultaneously
    // Only one writer, blocks all readers
}

// ============================================
// 7. STAMPED LOCK (Java 8+)
// ============================================
class StampedLockExample {
    private final StampedLock sl = new StampedLock();
    private double x, y;
    
    // Optimistic read - best performance when writes are rare
    public double distanceFromOrigin() {
        long stamp = sl.tryOptimisticRead();
        double currentX = x;
        double currentY = y;
        
        if (!sl.validate(stamp)) {
            // Data was modified, acquire read lock
            stamp = sl.readLock();
            try {
                currentX = x;
                currentY = y;
            } finally {
                sl.unlockRead(stamp);
            }
        }
        return Math.sqrt(currentX * currentX + currentY * currentY);
    }
    
    public void move(double deltaX, double deltaY) {
        long stamp = sl.writeLock();
        try {
            x += deltaX;
            y += deltaY;
        } finally {
            sl.unlockWrite(stamp);
        }
    }
}

// ============================================
// 8. EXECUTOR FRAMEWORK
// ============================================
class ExecutorExamples {
    public static void demonstrateExecutors() throws Exception {
        // Fixed Thread Pool
        ExecutorService fixedPool = Executors.newFixedThreadPool(3);
        for (int i = 0; i < 5; i++) {
            final int taskId = i;
            fixedPool.submit(() -> {
                System.out.println("Task " + taskId + " on " + Thread.currentThread().getName());
            });
        }
        
        // Cached Thread Pool - creates threads as needed
        ExecutorService cachedPool = Executors.newCachedThreadPool();
        
        // Single Thread Executor - sequential execution
        ExecutorService singleExecutor = Executors.newSingleThreadExecutor();
        
        // Scheduled Executor
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
        scheduler.schedule(() -> System.out.println("Delayed task"), 2, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(() -> System.out.println("Periodic task"), 0, 1, TimeUnit.SECONDS);
        
        fixedPool.shutdown();
        fixedPool.awaitTermination(1, TimeUnit.MINUTES);
    }
}

// ============================================
// 9. CUSTOM THREAD POOL EXECUTOR
// ============================================
class CustomThreadPoolExample {
    public static ThreadPoolExecutor createCustomPool() {
        int corePoolSize = 5;
        int maxPoolSize = 10;
        long keepAliveTime = 60L;
        TimeUnit unit = TimeUnit.SECONDS;
        BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(100);
        
        ThreadFactory threadFactory = new ThreadFactory() {
            private AtomicInteger count = new AtomicInteger(0);
            
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r);
                t.setName("CustomPool-" + count.incrementAndGet());
                t.setDaemon(false);
                return t;
            }
        };
        
        RejectedExecutionHandler handler = new ThreadPoolExecutor.CallerRunsPolicy();
        
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
            corePoolSize, maxPoolSize, keepAliveTime, unit,
            workQueue, threadFactory, handler
        );
        
        return executor;
    }
}

// ============================================
// 10. COMPLETABLE FUTURE (Java 8+)
// ============================================
class CompletableFutureExamples {
    public static void demonstrate() {
        // Simple async task
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
            try { Thread.sleep(1000); } catch (InterruptedException e) {}
            return "Hello";
        });
        
        // Chaining with thenApply
        CompletableFuture<String> result = future
            .thenApply(s -> s + " World")
            .thenApply(String::toUpperCase);
        
        // Non-blocking callback
        result.thenAccept(s -> System.out.println("Result: " + s));
        
        // Combining multiple futures
        CompletableFuture<Integer> future1 = CompletableFuture.supplyAsync(() -> 10);
        CompletableFuture<Integer> future2 = CompletableFuture.supplyAsync(() -> 20);
        
        CompletableFuture<Integer> combined = future1.thenCombine(future2, (a, b) -> a + b);
        
        // Exception handling
        CompletableFuture<String> withException = CompletableFuture.supplyAsync(() -> {
            if (true) throw new RuntimeException("Error!");
            return "Success";
        }).exceptionally(ex -> "Recovered from: " + ex.getMessage());
        
        // allOf - wait for all
        CompletableFuture<Void> allDone = CompletableFuture.allOf(future1, future2);
        
        // anyOf - wait for any
        CompletableFuture<Object> anyDone = CompletableFuture.anyOf(future1, future2);
    }
}

// ============================================
// 11. FORK/JOIN FRAMEWORK
// ============================================
class SumTask extends RecursiveTask<Long> {
    private static final int THRESHOLD = 1000;
    private final long[] array;
    private final int start;
    private final int end;
    
    public SumTask(long[] array, int start, int end) {
        this.array = array;
        this.start = start;
        this.end = end;
    }
    
    @Override
    protected Long compute() {
        if (end - start <= THRESHOLD) {
            // Small enough, compute directly
            long sum = 0;
            for (int i = start; i < end; i++) {
                sum += array[i];
            }
            return sum;
        } else {
            // Split into subtasks
            int mid = (start + end) / 2;
            SumTask leftTask = new SumTask(array, start, mid);
            SumTask rightTask = new SumTask(array, mid, end);
            
            leftTask.fork(); // Async execution
            long rightResult = rightTask.compute(); // Compute in current thread
            long leftResult = leftTask.join(); // Wait for result
            
            return leftResult + rightResult;
        }
    }
    
    public static void demonstrate() {
        long[] array = new long[10000];
        Arrays.fill(array, 1);
        
        ForkJoinPool pool = new ForkJoinPool();
        SumTask task = new SumTask(array, 0, array.length);
        long result = pool.invoke(task);
        System.out.println("Sum: " + result);
    }
}

// ============================================
// 12. CONCURRENT COLLECTIONS
// ============================================
class ConcurrentCollectionsExamples {
    public static void demonstrate() {
        // ConcurrentHashMap - thread-safe without locking entire map
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        map.put("A", 1);
        
        // Atomic operations (Java 8+)
        map.putIfAbsent("B", 2);
        map.computeIfAbsent("C", k -> 3);
        map.merge("A", 10, Integer::sum); // Atomic update
        
        // CopyOnWriteArrayList - snapshot for iterations
        CopyOnWriteArrayList<String> list = new CopyOnWriteArrayList<>();
        list.add("Item1");
        list.add("Item2");
        // Safe to iterate while other threads modify
        
        // BlockingQueue - producer-consumer
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(10);
        
        // Producer
        new Thread(() -> {
            try {
                queue.put("Message1"); // Blocks if full
            } catch (InterruptedException e) {}
        }).start();
        
        // Consumer
        new Thread(() -> {
            try {
                String msg = queue.take(); // Blocks if empty
                System.out.println("Consumed: " + msg);
            } catch (InterruptedException e) {}
        }).start();
        
        // ConcurrentSkipListMap - sorted concurrent map
        ConcurrentSkipListMap<Integer, String> sortedMap = new ConcurrentSkipListMap<>();
        sortedMap.put(3, "Three");
        sortedMap.put(1, "One");
        sortedMap.put(2, "Two");
    }
}

// ============================================
// 13. ATOMIC VARIABLES
// ============================================
class AtomicExamples {
    private AtomicInteger counter = new AtomicInteger(0);
    private AtomicReference<String> reference = new AtomicReference<>("initial");
    
    public void incrementCounter() {
        counter.incrementAndGet(); // Atomic
        counter.addAndGet(5);      // Atomic add
    }
    
    public void compareAndSwap() {
        // CAS operation
        String current = reference.get();
        boolean updated = reference.compareAndSet(current, "new value");
        
        // Update with function
        reference.updateAndGet(v -> v.toUpperCase());
    }
    
    // AtomicIntegerArray for arrays
    private AtomicIntegerArray array = new AtomicIntegerArray(10);
    
    public void arrayOperations() {
        array.set(0, 42);
        array.compareAndSet(0, 42, 100);
    }
}

// ============================================
// 14. COUNTDOWNLATCH
// ============================================
class CountDownLatchExample {
    public static void demonstrate() throws InterruptedException {
        int workerCount = 3;
        CountDownLatch latch = new CountDownLatch(workerCount);
        
        for (int i = 0; i < workerCount; i++) {
            final int workerId = i;
            new Thread(() -> {
                System.out.println("Worker " + workerId + " working...");
                try { Thread.sleep(1000); } catch (InterruptedException e) {}
                System.out.println("Worker " + workerId + " done");
                latch.countDown();
            }).start();
        }
        
        latch.await(); // Wait for all workers
        System.out.println("All workers completed!");
    }
}

// ============================================
// 15. CYCLIC BARRIER
// ============================================
class CyclicBarrierExample {
    public static void demonstrate() {
        int parties = 3;
        CyclicBarrier barrier = new CyclicBarrier(parties, () -> {
            System.out.println("All parties reached barrier, proceeding...");
        });
        
        for (int i = 0; i < parties; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    System.out.println("Thread " + threadId + " working on phase 1");
                    Thread.sleep(1000);
                    barrier.await(); // Wait for others
                    
                    System.out.println("Thread " + threadId + " working on phase 2");
                    Thread.sleep(1000);
                    barrier.await(); // Reusable!
                    
                    System.out.println("Thread " + threadId + " completed");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }
    }
}

// ============================================
// 16. SEMAPHORE
// ============================================
class SemaphoreExample {
    private final Semaphore semaphore = new Semaphore(3); // 3 permits
    
    public void accessResource(int threadId) {
        try {
            semaphore.acquire();
            System.out.println("Thread " + threadId + " acquired permit");
            Thread.sleep(2000); // Use resource
            System.out.println("Thread " + threadId + " releasing permit");
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            semaphore.release();
        }
    }
    
    public static void demonstrate() {
        SemaphoreExample example = new SemaphoreExample();
        for (int i = 0; i < 10; i++) {
            final int threadId = i;
            new Thread(() -> example.accessResource(threadId)).start();
        }
    }
}

// ============================================
// 17. PHASER (Java 7+)
// ============================================
class PhaserExample {
    public static void demonstrate() {
        Phaser phaser = new Phaser(1); // Register main thread
        
        for (int i = 0; i < 3; i++) {
            final int threadId = i;
            phaser.register(); // Register each thread
            
            new Thread(() -> {
                System.out.println("Thread " + threadId + " phase 1");
                phaser.arriveAndAwaitAdvance(); // Wait for phase 1
                
                System.out.println("Thread " + threadId + " phase 2");
                phaser.arriveAndAwaitAdvance(); // Wait for phase 2
                
                phaser.arriveAndDeregister(); // Done
            }).start();
        }
        
        phaser.arriveAndDeregister(); // Main thread done
    }
}

// ============================================
// 18. EXCHANGER
// ============================================
class ExchangerExample {
    public static void demonstrate() {
        Exchanger<String> exchanger = new Exchanger<>();
        
        new Thread(() -> {
            try {
                String data = "Data from Thread 1";
                String received = exchanger.exchange(data);
                System.out.println("Thread 1 received: " + received);
            } catch (InterruptedException e) {}
        }).start();
        
        new Thread(() -> {
            try {
                String data = "Data from Thread 2";
                String received = exchanger.exchange(data);
                System.out.println("Thread 2 received: " + received);
            } catch (InterruptedException e) {}
        }).start();
    }
}

// ============================================
// 19. PRODUCER-CONSUMER PATTERN
// ============================================
class ProducerConsumerExample {
    private final BlockingQueue<Integer> queue = new LinkedBlockingQueue<>(10);
    
    class Producer implements Runnable {
        @Override
        public void run() {
            try {
                for (int i = 0; i < 20; i++) {
                    queue.put(i);
                    System.out.println("Produced: " + i);
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {}
        }
    }
    
    class Consumer implements Runnable {
        @Override
        public void run() {
            try {
                while (true) {
                    Integer item = queue.take();
                    System.out.println("Consumed: " + item);
                    Thread.sleep(200);
                }
            } catch (InterruptedException e) {}
        }
    }
    
    public void start() {
        new Thread(new Producer()).start();
        new Thread(new Consumer()).start();
        new Thread(new Consumer()).start();
    }
}

// ============================================
// 20. THREAD-SAFE SINGLETON
// ============================================
class ThreadSafeSingleton {
    // Double-checked locking with volatile (Java 5+)
    private static volatile ThreadSafeSingleton instance;
    
    private ThreadSafeSingleton() {}
    
    public static ThreadSafeSingleton getInstance() {
        if (instance == null) {
            synchronized(ThreadSafeSingleton.class) {
                if (instance == null) {
                    instance = new ThreadSafeSingleton();
                }
            }
        }
        return instance;
    }
}

// Bill Pugh Singleton (Best approach)
class BillPughSingleton {
    private BillPughSingleton() {}
    
    private static class SingletonHelper {
        private static final BillPughSingleton INSTANCE = new BillPughSingleton();
    }
    
    public static BillPughSingleton getInstance() {
        return SingletonHelper.INSTANCE;
    }
}

// Enum Singleton (Joshua Bloch recommendation)
enum EnumSingleton {
    INSTANCE;
    
    public void doSomething() {
        System.out.println("Thread-safe by default");
    }
}

// ============================================
// 21. VIRTUAL THREADS (Java 19+, Java 21 stable)
// ============================================
class VirtualThreadsExample {
    public static void demonstrate() throws InterruptedException {
        // Creating virtual threads (Java 21+)
        Thread vThread = Thread.ofVirtual().start(() -> {
            System.out.println("Running on virtual thread");
        });
        
        // Using ExecutorService with virtual threads
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10000; i++) {
                final int taskId = i;
                executor.submit(() -> {
                    try {
                        Thread.sleep(1000);
                        System.out.println("Task " + taskId);
                    } catch (InterruptedException e) {}
                });
            }
        } // Auto-close waits for all tasks
        
        // Interview: Virtual threads vs Platform threads?
        // - Lightweight (millions possible)
        // - Managed by JVM, not OS
        // - Perfect for I/O-bound tasks
        // - Don't use for CPU-intensive tasks
    }
}

// ============================================
// 22. THREADLOCAL
// ============================================
class ThreadLocalExample {
    private static ThreadLocal<Integer> threadLocal = ThreadLocal.withInitial(() -> 0);
    
    public void incrementAndPrint() {
        int value = threadLocal.get();
        value++;
        threadLocal.set(value);
        System.out.println(Thread.currentThread().getName() + " value: " + value);
    }
    
    public static void demonstrate() {
        ThreadLocalExample example = new ThreadLocalExample();
        
        Runnable task = () -> {
            for (int i = 0; i < 3; i++) {
                example.incrementAndPrint();
            }
            threadLocal.remove(); // Important: prevent memory leak
        };
        
        new Thread(task, "Thread-1").start();
        new Thread(task, "Thread-2").start();
    }
}

// ============================================
// 23. CONDITION VARIABLES
// ============================================
class ConditionExample {
    private final Lock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();
    private final Queue<Integer> queue = new LinkedList<>();
    private final int capacity = 5;
    
    public void produce(int item) throws InterruptedException {
        lock.lock();
        try {
            while (queue.size() == capacity) {
                notFull.await(); // Wait until not full
            }
            queue.offer(item);
            System.out.println("Produced: " + item);
            notEmpty.signal(); // Signal consumers
        } finally {
            lock.unlock();
        }
    }
    
    public int consume() throws InterruptedException {
        lock.lock();
        try {
            while (queue.isEmpty()) {
                notEmpty.await(); // Wait until not empty
            }
            int item = queue.poll();
            System.out.println("Consumed: " + item);
            notFull.signal(); // Signal producers
            return item;
        } finally {
            lock.unlock();
        }
    }
}

// ============================================
// 24. PARALLEL STREAMS (Java 8+)
// ============================================
class ParallelStreamsExample {
    public static void demonstrate() {
        List<Integer> numbers = IntStream.range(0, 1000)
            .boxed()
            .collect(Collectors.toList());
        
        // Sequential stream
        long sum1 = numbers.stream()
            .mapToInt(Integer::intValue)
            .sum();
        
        // Parallel stream - uses ForkJoinPool
        long sum2 = numbers.parallelStream()
            .mapToInt(Integer::intValue)
            .sum();
        
        // Custom pool for parallel stream
        ForkJoinPool customPool = new ForkJoinPool(4);
        try {
            long sum3 = customPool.submit(() ->
                numbers.parallelStream()
                    .mapToInt(Integer::intValue)
                    .sum()
            ).get();
        } catch (Exception e) {}
        
        // Interview: When NOT to use parallel streams?
        // 1. Small datasets (overhead > benefit)
        // 2. Order-dependent operations
        // 3. Shared mutable state
        // 4. I/O operations (use virtual threads instead)
    }
}

// ============================================
// MAIN CLASS FOR TESTING
// ============================================
public class MultithreadingInterviewExamples {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Java Multithreading Interview Examples ===\n");
        
        // Uncomment to run specific examples:
        
        // ThreadLifecycleExample.demonstrate();
        // CountDownLatchExample.demonstrate();
        // CyclicBarrierExample.demonstrate();
        // SemaphoreExample.demonstrate();
        // SumTask.demonstrate();
        // CompletableFutureExamples.demonstrate();
        
        System.out.println("\nAll examples compiled successfully!");
    }
}