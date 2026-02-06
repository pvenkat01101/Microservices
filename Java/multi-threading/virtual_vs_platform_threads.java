import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import java.util.ArrayList;
import java.util.List;

/**
 * VIRTUAL THREADS vs PLATFORM THREADS - COMPREHENSIVE COMPARISON
 * 
 * Project Loom - Java 19 (Preview), Java 21 (Stable)
 * 
 * INTERVIEW TOPICS COVERED:
 * 1. What are Virtual Threads?
 * 2. Platform Threads vs Virtual Threads
 * 3. Performance comparison with 10,000+ tasks
 * 4. When to use which
 * 5. Real-world examples
 * 6. Common pitfalls
 */

public class VirtualThreadsDeepDive {
    
    // ============================================
    // PART 1: FUNDAMENTAL CONCEPTS
    // ============================================
    
    /**
     * INTERVIEW EXPLANATION: What are Virtual Threads?
     * 
     * PLATFORM THREADS (Traditional):
     * - Heavyweight OS threads (1:1 mapping)
     * - Each thread = 1-2 MB stack memory
     * - Limited by OS (typically 1000-10000 threads max)
     * - Context switching expensive
     * - Managed by OS scheduler
     * 
     * VIRTUAL THREADS (Project Loom):
     * - Lightweight, JVM-managed threads
     * - Mounted on carrier threads (platform threads)
     * - Millions possible (limited by heap, not OS)
     * - Cheap context switching (no OS involvement)
     * - Unmounted during blocking operations
     * 
     * KEY INSIGHT:
     * Virtual threads are NOT faster for CPU-bound tasks.
     * They excel at I/O-bound tasks with many blocking operations.
     */
    
    static class ConceptExplanation {
        
        /**
         * PLATFORM THREAD MODEL
         * 
         * Thread Pool → [T1] [T2] [T3] [T4]  (OS Threads)
         *                ↓    ↓    ↓    ↓
         *               Task1 Task2 Task3 Task4
         * 
         * Problem: If Task1 blocks (I/O), T1 sits idle consuming resources
         * Limited concurrency: Only 4 concurrent tasks
         */
        
        /**
         * VIRTUAL THREAD MODEL
         * 
         * Carrier Pool → [C1] [C2]  (Platform Threads)
         *                 ↓    ↓
         * Virtual →     [V1] [V2] [V3] [V4] [V5] [V6]...  (Thousands!)
         * 
         * When V1 blocks:
         * 1. V1 unmounts from C1
         * 2. C1 picks up V3
         * 3. V1 parks (consumes no CPU)
         * 4. When I/O completes, V1 remounts on available carrier
         * 
         * Benefit: Carriers never idle, high throughput
         */
        
        public static void explainConcepts() {
            System.out.println("=== VIRTUAL THREADS CONCEPTS ===\n");
            
            System.out.println("PLATFORM THREAD:");
            System.out.println("- 1 Java thread = 1 OS thread");
            System.out.println("- ~1-2 MB per thread");
            System.out.println("- Limited to thousands");
            System.out.println("- Blocking = wasted resources\n");
            
            System.out.println("VIRTUAL THREAD:");
            System.out.println("- Millions of virtual threads");
            System.out.println("- Mount on carrier threads (platform)");
            System.out.println("- Unmount when blocking (I/O, sleep)");
            System.out.println("- Carrier continues with other virtual threads");
            System.out.println("- Perfect for I/O-bound workloads\n");
        }
    }
    
    // ============================================
    // PART 2: BASIC USAGE EXAMPLES
    // ============================================
    
    static class BasicUsage {
        
        /**
         * Creating Platform Thread (Traditional way)
         */
        public static void platformThreadExample() {
            Thread platformThread = new Thread(() -> {
                System.out.println("Platform thread: " + Thread.currentThread());
            });
            platformThread.start();
        }
        
        /**
         * Creating Virtual Thread (Java 21+)
         */
        public static void virtualThreadExample() {
            // Method 1: Thread.ofVirtual()
            Thread virtualThread = Thread.ofVirtual().start(() -> {
                System.out.println("Virtual thread: " + Thread.currentThread());
            });
            
            // Method 2: Thread.startVirtualThread()
            Thread.startVirtualThread(() -> {
                System.out.println("Virtual thread (simpler): " + Thread.currentThread());
            });
            
            // Method 3: Executors.newVirtualThreadPerTaskExecutor()
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                executor.submit(() -> {
                    System.out.println("Virtual thread via executor: " + Thread.currentThread());
                });
            }
        }
        
        /**
         * INTERVIEW TIP: Explain Thread.ofVirtual() API
         */
        public static void explainAPI() {
            // Builder pattern
            Thread vThread = Thread.ofVirtual()
                .name("my-virtual-thread")
                .unstarted(() -> {
                    System.out.println("Custom named virtual thread");
                });
            
            vThread.start();
            
            // Platform thread for comparison
            Thread pThread = Thread.ofPlatform()
                .name("my-platform-thread")
                .start(() -> {
                    System.out.println("Platform thread");
                });
        }
    }
    
    // ============================================
    // PART 3: PERFORMANCE COMPARISON - 10,000+ TASKS
    // ============================================
    
    static class PerformanceComparison {
        
        /**
         * SCENARIO 1: I/O-Bound Tasks (Virtual threads SHINE here)
         * Simulating network call, database query, file I/O
         */
        public static void compareIOBound() throws InterruptedException {
            int numTasks = 10_000;
            int sleepTimeMs = 100; // Simulating I/O delay
            
            System.out.println("\n=== I/O-BOUND TASKS (" + numTasks + " tasks) ===");
            
            // Test 1: Platform threads with thread pool
            Instant start = Instant.now();
            try (ExecutorService executor = Executors.newFixedThreadPool(200)) {
                CountDownLatch latch = new CountDownLatch(numTasks);
                
                for (int i = 0; i < numTasks; i++) {
                    executor.submit(() -> {
                        try {
                            Thread.sleep(sleepTimeMs); // Simulating I/O
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        latch.countDown();
                    });
                }
                
                latch.await();
            }
            Duration platformDuration = Duration.between(start, Instant.now());
            
            // Test 2: Virtual threads
            start = Instant.now();
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                CountDownLatch latch = new CountDownLatch(numTasks);
                
                for (int i = 0; i < numTasks; i++) {
                    executor.submit(() -> {
                        try {
                            Thread.sleep(sleepTimeMs); // Simulating I/O
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        latch.countDown();
                    });
                }
                
                latch.await();
            }
            Duration virtualDuration = Duration.between(start, Instant.now());
            
            // Results
            System.out.println("Platform threads (200 pool): " + platformDuration.toMillis() + " ms");
            System.out.println("Virtual threads: " + virtualDuration.toMillis() + " ms");
            System.out.println("Speedup: " + (platformDuration.toMillis() / (double) virtualDuration.toMillis()) + "x");
            
            /**
             * INTERVIEW EXPLANATION:
             * 
             * Platform threads (200 pool):
             * - 10,000 tasks / 200 threads = 50 batches
             * - Each batch takes ~100ms
             * - Total: 50 * 100ms = ~5000ms
             * 
             * Virtual threads:
             * - All 10,000 tasks start simultaneously
             * - All sleep (unmount from carriers)
             * - All wake up after ~100ms
             * - Total: ~100ms
             * 
             * Result: Virtual threads ~50x faster for I/O-bound!
             */
        }
        
        /**
         * SCENARIO 2: CPU-Bound Tasks (Virtual threads NO advantage)
         */
        public static void compareCPUBound() throws InterruptedException {
            int numTasks = 1000; // Fewer tasks for CPU-bound
            
            System.out.println("\n=== CPU-BOUND TASKS (" + numTasks + " tasks) ===");
            
            Runnable cpuWork = () -> {
                // CPU-intensive calculation
                long sum = 0;
                for (long i = 0; i < 1_000_000; i++) {
                    sum += i * i;
                }
            };
            
            // Test 1: Platform threads
            Instant start = Instant.now();
            try (ExecutorService executor = Executors.newFixedThreadPool(
                    Runtime.getRuntime().availableProcessors())) {
                
                List<Future<?>> futures = new ArrayList<>();
                for (int i = 0; i < numTasks; i++) {
                    futures.add(executor.submit(cpuWork));
                }
                
                for (Future<?> future : futures) {
                    try {
                        future.get();
                    } catch (ExecutionException e) {
                        e.printStackTrace();
                    }
                }
            }
            Duration platformDuration = Duration.between(start, Instant.now());
            
            // Test 2: Virtual threads
            start = Instant.now();
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                List<Future<?>> futures = new ArrayList<>();
                for (int i = 0; i < numTasks; i++) {
                    futures.add(executor.submit(cpuWork));
                }
                
                for (Future<?> future : futures) {
                    try {
                        future.get();
                    } catch (ExecutionException e) {
                        e.printStackTrace();
                    }
                }
            }
            Duration virtualDuration = Duration.between(start, Instant.now());
            
            System.out.println("Platform threads: " + platformDuration.toMillis() + " ms");
            System.out.println("Virtual threads: " + virtualDuration.toMillis() + " ms");
            
            /**
             * INTERVIEW EXPLANATION:
             * 
             * CPU-bound tasks: Virtual threads have NO advantage
             * - Both use same number of CPU cores
             * - Virtual threads add overhead of mounting/unmounting
             * - Platform threads slightly faster or same
             * 
             * KEY POINT: Virtual threads don't make code run faster,
             * they make better use of resources during blocking I/O
             */
        }
        
        /**
         * SCENARIO 3: Mixed Workload (Realistic scenario)
         */
        public static void compareMixedWorkload() throws InterruptedException {
            int numTasks = 10_000;
            
            System.out.println("\n=== MIXED WORKLOAD (" + numTasks + " tasks) ===");
            System.out.println("Each task: HTTP call → DB query → Processing");
            
            Runnable mixedTask = () -> {
                try {
                    // Simulate HTTP call
                    Thread.sleep(50);
                    
                    // Simulate CPU processing
                    long sum = 0;
                    for (int i = 0; i < 100_000; i++) {
                        sum += i;
                    }
                    
                    // Simulate DB query
                    Thread.sleep(30);
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            };
            
            // Platform threads
            Instant start = Instant.now();
            try (ExecutorService executor = Executors.newFixedThreadPool(200)) {
                CountDownLatch latch = new CountDownLatch(numTasks);
                
                for (int i = 0; i < numTasks; i++) {
                    executor.submit(() -> {
                        mixedTask.run();
                        latch.countDown();
                    });
                }
                
                latch.await();
            }
            Duration platformDuration = Duration.between(start, Instant.now());
            
            // Virtual threads
            start = Instant.now();
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                CountDownLatch latch = new CountDownLatch(numTasks);
                
                for (int i = 0; i < numTasks; i++) {
                    executor.submit(() -> {
                        mixedTask.run();
                        latch.countDown();
                    });
                }
                
                latch.await();
            }
            Duration virtualDuration = Duration.between(start, Instant.now());
            
            System.out.println("Platform threads (200 pool): " + platformDuration.toMillis() + " ms");
            System.out.println("Virtual threads: " + virtualDuration.toMillis() + " ms");
            System.out.println("Improvement: " + (platformDuration.toMillis() / (double) virtualDuration.toMillis()) + "x");
        }
    }
    
    // ============================================
    // PART 4: REAL-WORLD USE CASES
    // ============================================
    
    static class RealWorldExamples {
        
        /**
         * USE CASE 1: Web Server - Handling concurrent requests
         */
        public static void webServerExample() {
            System.out.println("\n=== WEB SERVER EXAMPLE ===");
            
            // Traditional approach with platform threads
            ExecutorService traditionalServer = Executors.newFixedThreadPool(200);
            
            // Modern approach with virtual threads
            ExecutorService modernServer = Executors.newVirtualThreadPerTaskExecutor();
            
            // Simulate handling request
            Runnable handleRequest = () -> {
                try {
                    // Parse request
                    Thread.sleep(5);
                    
                    // Database query
                    Thread.sleep(20);
                    
                    // External API call
                    Thread.sleep(30);
                    
                    // Build response
                    Thread.sleep(5);
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            };
            
            /**
             * INTERVIEW EXPLANATION:
             * 
             * Traditional (200 thread pool):
             * - Can handle 200 concurrent requests
             * - Request 201 waits in queue
             * - Threads blocked during I/O (wasted)
             * 
             * Virtual threads:
             * - Can handle 100,000+ concurrent requests
             * - Requests don't queue up
             * - Threads unmount during I/O
             * - Better throughput, lower latency
             */
            
            System.out.println("Traditional: Limited to 200 concurrent requests");
            System.out.println("Virtual: Can handle 100,000+ concurrent requests");
            
            traditionalServer.shutdown();
            modernServer.shutdown();
        }
        
        /**
         * USE CASE 2: Batch Processing - Processing millions of records
         */
        public static void batchProcessingExample() throws InterruptedException {
            System.out.println("\n=== BATCH PROCESSING EXAMPLE ===");
            
            int numRecords = 100_000;
            
            // With virtual threads
            Instant start = Instant.now();
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                CountDownLatch latch = new CountDownLatch(numRecords);
                
                for (int i = 0; i < numRecords; i++) {
                    final int recordId = i;
                    executor.submit(() -> {
                        try {
                            // Fetch from DB
                            Thread.sleep(10);
                            
                            // Process
                            String processed = "Record-" + recordId + "-processed";
                            
                            // Write to output
                            Thread.sleep(5);
                            
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        latch.countDown();
                    });
                }
                
                latch.await();
            }
            Duration duration = Duration.between(start, Instant.now());
            
            System.out.println("Processed " + numRecords + " records in " + duration.toMillis() + " ms");
            System.out.println("With platform threads (1000 pool): Would take ~" + (numRecords / 1000 * 15) + " ms");
        }
        
        /**
         * USE CASE 3: Microservices - Calling multiple services
         */
        public static void microservicesExample() throws InterruptedException, ExecutionException {
            System.out.println("\n=== MICROSERVICES EXAMPLE ===");
            
            // Scenario: Aggregate data from 5 microservices
            
            try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
                
                // Call all services in parallel
                Future<String> userService = executor.submit(() -> {
                    Thread.sleep(100); // Simulate API call
                    return "User Data";
                });
                
                Future<String> orderService = executor.submit(() -> {
                    Thread.sleep(150);
                    return "Order Data";
                });
                
                Future<String> inventoryService = executor.submit(() -> {
                    Thread.sleep(80);
                    return "Inventory Data";
                });
                
                Future<String> paymentService = executor.submit(() -> {
                    Thread.sleep(120);
                    return "Payment Data";
                });
                
                Future<String> shippingService = executor.submit(() -> {
                    Thread.sleep(90);
                    return "Shipping Data";
                });
                
                // Aggregate results
                String aggregated = userService.get() + ", " +
                                  orderService.get() + ", " +
                                  inventoryService.get() + ", " +
                                  paymentService.get() + ", " +
                                  shippingService.get();
                
                System.out.println("Aggregated: " + aggregated);
                System.out.println("Total time: ~150ms (max of all calls)");
                System.out.println("Without parallel: ~540ms (sum of all calls)");
            }
        }
    }
    
    // ============================================
    // PART 5: COMMON PITFALLS & BEST PRACTICES
    // ============================================
    
    static class PitfallsAndBestPractices {
        
        /**
         * PITFALL 1: Using synchronized blocks
         * Virtual threads should avoid synchronized - causes pinning
         */
        public static void pitfall_Synchronized() {
            System.out.println("\n=== PITFALL: synchronized blocks ===");
            
            Object lock = new Object();
            
            // BAD: Virtual thread gets pinned to carrier
            Thread.ofVirtual().start(() -> {
                synchronized (lock) {
                    try {
                        Thread.sleep(100); // Virtual thread PINNED during sleep!
                    } catch (InterruptedException e) {}
                }
            });
            
            // GOOD: Use ReentrantLock instead
            ReentrantLock betterLock = new ReentrantLock();
            Thread.ofVirtual().start(() -> {
                betterLock.lock();
                try {
                    Thread.sleep(100); // Virtual thread can unmount
                } catch (InterruptedException e) {
                } finally {
                    betterLock.unlock();
                }
            });
            
            System.out.println("✗ synchronized: Pins virtual thread to carrier");
            System.out.println("✓ ReentrantLock: Allows virtual thread to unmount");
        }
        
        /**
         * PITFALL 2: Thread Pools with virtual threads
         */
        public static void pitfall_ThreadPools() {
            System.out.println("\n=== PITFALL: Thread pools with virtual threads ===");
            
            // BAD: Don't pool virtual threads
            ExecutorService badExecutor = Executors.newFixedThreadPool(10, 
                Thread.ofVirtual().factory());
            
            // GOOD: Create virtual thread per task
            ExecutorService goodExecutor = Executors.newVirtualThreadPerTaskExecutor();
            
            System.out.println("✗ Pooling virtual threads: Defeats the purpose");
            System.out.println("✓ Thread-per-task: Cheap to create millions");
            
            badExecutor.shutdown();
            goodExecutor.shutdown();
        }
        
        /**
         * PITFALL 3: ThreadLocal with virtual threads
         */
        public static void pitfall_ThreadLocal() {
            System.out.println("\n=== PITFALL: ThreadLocal with virtual threads ===");
            
            ThreadLocal<String> threadLocal = new ThreadLocal<>();
            
            // With platform threads: OK (limited threads)
            // With virtual threads: PROBLEM (millions of threads = millions of copies)
            
            System.out.println("✗ ThreadLocal: Memory leak with millions of virtual threads");
            System.out.println("✓ Use scoped values or pass data explicitly");
        }
        
        /**
         * BEST PRACTICE 1: When to use virtual threads
         */
        public static void bestPractice_WhenToUse() {
            System.out.println("\n=== WHEN TO USE VIRTUAL THREADS ===");
            
            System.out.println("\n✓ GOOD USE CASES:");
            System.out.println("  - I/O-bound applications (web servers, microservices)");
            System.out.println("  - High concurrency (10,000+ concurrent operations)");
            System.out.println("  - Blocking operations (network, database, file I/O)");
            System.out.println("  - Request-per-thread model");
            
            System.out.println("\n✗ BAD USE CASES:");
            System.out.println("  - CPU-intensive tasks");
            System.out.println("  - Small number of tasks (< 1000)");
            System.out.println("  - Code with synchronized blocks");
            System.out.println("  - Native code / JNI calls");
        }
        
        /**
         * BEST PRACTICE 2: Structured Concurrency (Java 21+)
         */
        public static void bestPractice_StructuredConcurrency() throws InterruptedException {
            System.out.println("\n=== STRUCTURED CONCURRENCY ===");
            
            // Traditional approach: Manual lifecycle management
            ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
            Future<?> task1 = executor.submit(() -> {});
            Future<?> task2 = executor.submit(() -> {});
            // Problem: Must manually wait, handle errors, shutdown
            
            executor.shutdown();
            
            /**
             * Structured Concurrency (Preview):
             * try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
             *     Future<String> task1 = scope.fork(() -> fetchUser());
             *     Future<String> task2 = scope.fork(() -> fetchOrder());
             *     
             *     scope.join();  // Wait for all
             *     scope.throwIfFailed();  // Propagate errors
             *     
             *     return task1.resultNow() + task2.resultNow();
             * }  // Auto-close cancels unfinished tasks
             */
            
            System.out.println("Structured Concurrency: Better lifecycle management");
            System.out.println("- Automatic cleanup");
            System.out.println("- Error propagation");
            System.out.println("- Cancellation of subtasks");
        }
    }
    
    // ============================================
    // PART 6: INTERVIEW QUESTIONS & ANSWERS
    // ============================================
    
    static class InterviewQA {
        
        public static void printInterviewAnswers() {
            System.out.println("\n=== INTERVIEW Q&A ===\n");
            
            System.out.println("Q1: What are virtual threads?");
            System.out.println("A: Lightweight threads managed by JVM, not OS. Can create millions.");
            System.out.println("   They mount on carrier threads and unmount during blocking I/O.\n");
            
            System.out.println("Q2: How do virtual threads improve performance?");
            System.out.println("A: Not faster execution. Better resource utilization during I/O.");
            System.out.println("   Platform threads block and waste resources. Virtual threads unmount.\n");
            
            System.out.println("Q3: When NOT to use virtual threads?");
            System.out.println("A: CPU-bound tasks, code with synchronized blocks, native calls,");
            System.out.println("   small number of tasks where overhead isn't justified.\n");
            
            System.out.println("Q4: What is pinning?");
            System.out.println("A: When virtual thread can't unmount from carrier.");
            System.out.println("   Happens with synchronized blocks or native calls.");
            System.out.println("   Solution: Use ReentrantLock instead of synchronized.\n");
            
            System.out.println("Q5: How many virtual threads can I create?");
            System.out.println("A: Millions. Limited by heap memory, not OS threads.");
            System.out.println("   Platform threads: ~1MB each, limited to thousands.");
            System.out.println("   Virtual threads: Few KB each, millions possible.\n");
            
            System.out.println("Q6: Should I pool virtual threads?");
            System.out.println("A: NO! Virtual threads are cheap to create.");
            System.out.println("   Use Executors.newVirtualThreadPerTaskExecutor().");
            System.out.println("   Pooling defeats the purpose.\n");
        }
    }
    
    // ============================================
    // MAIN - RUN ALL EXAMPLES
    // ============================================
    
    public static void main(String[] args) throws Exception {
        System.out.println("╔════════════════════════════════════════════╗");
        System.out.println("║  VIRTUAL THREADS vs PLATFORM THREADS      ║");
        System.out.println("║  Java 21+ (Project Loom)                  ║");
        System.out.println("╚════════════════════════════════════════════╝");
        
        // Concepts
        ConceptExplanation.explainConcepts();
        
        // Performance comparisons
        PerformanceComparison.compareIOBound();
        PerformanceComparison.compareCPUBound();
        PerformanceComparison.compareMixedWorkload();
        
        // Real-world examples
        RealWorldExamples.webServerExample();
        RealWorldExamples.batchProcessingExample();
        RealWorldExamples.microservicesExample();
        
        // Pitfalls
        PitfallsAndBestPractices.pitfall_Synchronized();
        PitfallsAndBestPractices.pitfall_ThreadPools();
        PitfallsAndBestPractices.pitfall_ThreadLocal();
        PitfallsAndBestPractices.bestPractice_WhenToUse();
        
        // Interview Q&A
        InterviewQA.printInterviewAnswers();
        
        System.out.println("\n╔════════════════════════════════════════════╗");
        System.out.println("║  KEY TAKEAWAY FOR INTERVIEW               ║");
        System.out.println("╠════════════════════════════════════════════╣");
        System.out.println("║  Virtual threads don't make code faster   ║");
        System.out.println("║  They enable MASSIVE CONCURRENCY           ║");
        System.out.println("║  Perfect for I/O-bound, high-concurrency  ║");
        System.out.println("║  10,000+ tasks? Use virtual threads!      ║");
        System.out.println("╚════════════════════════════════════════════╝");
    }
}

/**
 * ============================================
 * CHEAT SHEET FOR INTERVIEW
 * ============================================
 * 
 * WHEN TO USE VIRTUAL THREADS:
 * ✓ Web servers / REST APIs
 * ✓ Microservices communication
 * ✓ Database operations
 * ✓ File I/O
 * ✓ 10,000+ concurrent tasks
 * 
 * WHEN NOT TO USE:
 * ✗ CPU-intensive computation
 * ✗ synchronized blocks (use ReentrantLock)
 * ✗ Small number of tasks
 * ✗ Native code / JNI
 * 
 * PERFORMANCE:
 * - I/O-bound: 10-50x faster
 * - CPU-bound: Same or slower
 * - Memory: Virtual thread = Few KB, Platform = 1-2 MB
 * 
 * API:
 * Thread.ofVirtual().start(() -> {});
 * Executors.newVirtualThreadPerTaskExecutor();
 * 
 * COMMON MISTAKES:
 * ✗ Pooling virtual threads
 * ✗ Using synchronized
 * ✗ Using ThreadLocal excessively
 */