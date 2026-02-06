import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;

/**
 * CONCURRENTHASHMAP DEEP DIVE - INTERVIEW PREPARATION
 * 
 * This file covers:
 * 1. Internal working of ConcurrentHashMap
 * 2. Performance comparison with synchronized HashMap
 * 3. Implementation from scratch (simplified version)
 * 4. Real-world use cases
 */

// ============================================
// PART 1: COMPARISON - ConcurrentHashMap vs Synchronized HashMap
// ============================================

class HashMapComparison {
    
    /**
     * INTERVIEW QUESTION: What's the difference between ConcurrentHashMap 
     * and Collections.synchronizedMap(HashMap)?
     * 
     * SYNCHRONIZED HASHMAP:
     * - Uses single lock for entire map
     * -put(), get(), remove() - all synchronized on same lock
     * - Only ONE thread can access at a time (read OR write)
     * - Iteration requires external synchronization
     * 
     * CONCURRENTHASHMAP:
     * - Uses segment-level locking (Java 7) or node-level locking (Java 8+)
     * - Multiple threads can read/write different buckets simultaneously
     * - Reads are lock-free (mostly)
     * - Better scalability and performance
     */
    
    public static void demonstratePerformance() {
        int numThreads = 10;
        int operationsPerThread = 10000;
        
        // Test 1: Synchronized HashMap
        Map<Integer, Integer> syncMap = Collections.synchronizedMap(new HashMap<>());
        long syncTime = measurePerformance(syncMap, numThreads, operationsPerThread);
        
        // Test 2: ConcurrentHashMap
        Map<Integer, Integer> concurrentMap = new ConcurrentHashMap<>();
        long concurrentTime = measurePerformance(concurrentMap, numThreads, operationsPerThread);
        
        System.out.println("Synchronized HashMap: " + syncTime + " ms");
        System.out.println("ConcurrentHashMap: " + concurrentTime + " ms");
        System.out.println("ConcurrentHashMap is " + (syncTime / concurrentTime) + "x faster");
    }
    
    private static long measurePerformance(Map<Integer, Integer> map, int numThreads, int opsPerThread) {
        CountDownLatch latch = new CountDownLatch(numThreads);
        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            new Thread(() -> {
                Random random = new Random();
                for (int j = 0; j < opsPerThread; j++) {
                    int key = random.nextInt(1000);
                    
                    // Mix of operations
                    if (j % 3 == 0) {
                        map.put(key, threadId);
                    } else if (j % 3 == 1) {
                        map.get(key);
                    } else {
                        map.remove(key);
                    }
                }
                latch.countDown();
            }).start();
        }
        
        try {
            latch.await();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        return System.currentTimeMillis() - startTime;
    }
}

// ============================================
// PART 2: INTERNAL WORKING OF CONCURRENTHASHMAP
// ============================================

/**
 * INTERVIEW EXPLANATION:
 * 
 * JAVA 8+ IMPLEMENTATION (Current):
 * --------------------------------
 * 1. Array of Nodes (buckets) - similar to HashMap
 * 2. Each bucket can be:
 *    - Single Node (no collision)
 *    - Linked List (collision, few elements)
 *    - Red-Black Tree (collision, many elements, 8+ threshold)
 * 
 * 3. LOCKING STRATEGY:
 *    - Lock only the specific bucket being modified
 *    - Uses CAS (Compare-And-Swap) for atomic updates
 *    - synchronized block only on first node of bucket
 * 
 * 4. READ OPERATIONS (get):
 *    - Almost always lock-free
 *    - Uses volatile reads
 *    - No blocking unless resizing
 * 
 * 5. WRITE OPERATIONS (put):
 *    - Lock only the affected bucket
 *    - Other buckets remain accessible
 *    - Uses CAS for initialization
 * 
 * 6. SIZE CALCULATION:
 *    - baseCount + counterCells (distributed counter)
 *    - Avoids contention on single counter
 * 
 * KEY POINTS TO MENTION:
 * - Thread-safe without locking entire map
 * - Better concurrency than synchronized HashMap
 * - Null keys/values NOT allowed (helps in concurrent scenarios)
 * - Fail-safe iterators (won't throw ConcurrentModificationException)
 * - size() and isEmpty() are approximate in concurrent scenarios
 */

class ConcurrentHashMapInternals {
    
    /**
     * INTERVIEW QUESTION: How does ConcurrentHashMap achieve thread-safety?
     */
    public static void explainInternals() {
        System.out.println("ConcurrentHashMap Internal Working:\n");
        
        System.out.println("1. STRUCTURE:");
        System.out.println("   Node<K,V>[] table - array of buckets");
        System.out.println("   Each bucket is locked independently");
        System.out.println();
        
        System.out.println("2. PUT OPERATION:");
        System.out.println("   - Calculate hash & find bucket");
        System.out.println("   - If bucket empty: CAS to insert");
        System.out.println("   - If bucket exists: synchronized on first node");
        System.out.println("   - Traverse linked list/tree and insert");
        System.out.println();
        
        System.out.println("3. GET OPERATION:");
        System.out.println("   - Hash & find bucket");
        System.out.println("   - Volatile read (no locking)");
        System.out.println("   - Traverse and return");
        System.out.println();
        
        System.out.println("4. SIZE OPERATION:");
        System.out.println("   - baseCount (single counter)");
        System.out.println("   - counterCells[] (distributed for high contention)");
        System.out.println("   -Sum all for final size");
    }
}

// ============================================
// PART 3: SIMPLIFIED IMPLEMENTATION OF CONCURRENTHASHMAP
// ============================================

/**
 * INTERVIEW TASK: Implement a simplified ConcurrentHashMap
 * 
 * This implementation demonstrates the core concepts:
 * - Segment-based locking (simplified Java 7 style for clarity)
 * - Thread-safe operations
 * - Better concurrency than single lock
 */
class SimplifiedConcurrentHashMap<K, V> {
    
    // Node class - same as HashMap
    static class Node<K, V> {
        final int hash;
        final K key;
        volatile V value;
        volatile Node<K, V> next;
        
        Node(int hash, K key, V value, Node<K, V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
    
    // Segment class - each segment has its own lock
    static class Segment<K, V> {
        private final ReentrantLock lock = new ReentrantLock();
        private Node<K, V>[] table;
        private int count;
        
        @SuppressWarnings("unchecked")
        Segment(int capacity) {
            this.table = (Node<K, V>[]) new Node[capacity];
            this.count = 0;
        }
        
        V put(K key, V value, int hash) {
            lock.lock();
            try {
                int index = hash & (table.length - 1);
                Node<K, V> first = table[index];
                
                // Check if key already exists
                for (Node<K, V> e = first; e != null; e = e.next) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        V oldValue = e.value;
                        e.value = value;
                        return oldValue;
                    }
                }
                
                // Insert new node at head
                table[index] = new Node<>(hash, key, value, first);
                count++;
                return null;
            } finally {
                lock.unlock();
            }
        }
        
        V get(K key, int hash) {
            // No lock needed for reads (in real ConcurrentHashMap)
            // Using lock here for simplification
            int index = hash & (table.length - 1);
            Node<K, V> e = table[index];
            
            while (e != null) {
                if (e.hash == hash && Objects.equals(e.key, key)) {
                    return e.value;
                }
                e = e.next;
            }
            return null;
        }
        
        V remove(K key, int hash) {
            lock.lock();
            try {
                int index = hash & (table.length - 1);
                Node<K, V> first = table[index];
                Node<K, V> e = first;
                Node<K, V> pred = null;
                
                while (e != null) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        V oldValue = e.value;
                        if (pred == null) {
                            table[index] = e.next;
                        } else {
                            pred.next = e.next;
                        }
                        count--;
                        return oldValue;
                    }
                    pred = e;
                    e = e.next;
                }
                return null;
            } finally {
                lock.unlock();
            }
        }
    }
    
    // Main map fields
    private final Segment<K, V>[] segments;
    private final int segmentMask;
    private final int segmentShift;
    
    @SuppressWarnings("unchecked")
    public SimplifiedConcurrentHashMap(int initialCapacity, int concurrencyLevel) {
        // Find power of 2 >= concurrencyLevel
        int ssize = 1;
        int sshift = 0;
        while (ssize < concurrencyLevel) {
            ssize <<= 1;
            sshift++;
        }
        this.segmentShift = 32 - sshift;
        this.segmentMask = ssize - 1;
        
        this.segments = (Segment<K, V>[]) new Segment[ssize];
        int cap = initialCapacity / ssize;
        if (cap * ssize < initialCapacity) cap++;
        
        for (int i = 0; i < segments.length; i++) {
            segments[i] = new Segment<>(cap);
        }
    }
    
    public SimplifiedConcurrentHashMap() {
        this(16, 16);
    }
    
    // Hash function
    private int hash(Object key) {
        int h = key.hashCode();
        // Spread bits for better distribution
        h ^= (h >>> 20) ^ (h >>> 12);
        return h ^ (h >>> 7) ^ (h >>> 4);
    }
    
    // Get segment for key
    private Segment<K, V> segmentFor(int hash) {
        return segments[(hash >>> segmentShift) & segmentMask];
    }
    
    // PUBLIC API
    
    public V put(K key, V value) {
        if (key == null || value == null) {
            throw new NullPointerException();
        }
        int hash = hash(key);
        return segmentFor(hash).put(key, value, hash);
    }
    
    public V get(K key) {
        if (key == null) {
            throw new NullPointerException();
        }
        int hash = hash(key);
        return segmentFor(hash).get(key, hash);
    }
    
    public V remove(K key) {
        if (key == null) {
            throw new NullPointerException();
        }
        int hash = hash(key);
        return segmentFor(hash).remove(key, hash);
    }
    
    public int size() {
        int sum = 0;
        for (Segment<K, V> segment : segments) {
            sum += segment.count;
        }
        return sum;
    }
    
    /**
     * INTERVIEW EXPLANATION OF THIS IMPLEMENTATION:
     * 
     * 1. SEGMENTATION:
     *    - Map divided into N segments (default 16)
     *    - Each segment is independently locked
     *    - Allows N concurrent writers (one per segment)
     * 
     * 2. HASH DISTRIBUTION:
     *    - High bits determine segment
     *    - Low bits determine bucket within segment
     *    - Good hash function spreads keys evenly
     * 
     * 3. LOCKING:
     *    - Only lock when modifying (put/remove)
     *    - Lock only affected segment, not entire map
     *    - Other segments remain accessible
     * 
     * 4. WHY NULL NOT ALLOWED:
     *    - get() returns null for "not found"
     *    - Can't distinguish between null value and missing key
     *    - In concurrent scenarios, this ambiguity is problematic
     */
}

// ============================================
// PART 4: REAL-WORLD USE CASES
// ============================================

/**
 * USE CASE 1: CACHE IMPLEMENTATION
 */
class ThreadSafeCache<K, V> {
    private final ConcurrentHashMap<K, V> cache = new ConcurrentHashMap<>();
    private final int maxSize;
    
    public ThreadSafeCache(int maxSize) {
        this.maxSize = maxSize;
    }
    
    public V get(K key) {
        return cache.get(key);
    }
    
    public void put(K key, V value) {
        // Atomic operation - only put if absent
        cache.putIfAbsent(key, value);
        
        // Simple eviction (not LRU, just size-based)
        if (cache.size() > maxSize) {
            // Remove first entry (random in ConcurrentHashMap)
            Iterator<K> iterator = cache.keySet().iterator();
            if (iterator.hasNext()) {
                cache.remove(iterator.next());
            }
        }
    }
    
    /**
     * COMPUTE IF ABSENT - Atomic lazy initialization
     * Perfect for expensive computations
     */
    public V getOrCompute(K key, java.util.function.Function<K, V> computeFunction) {
        return cache.computeIfAbsent(key, computeFunction);
    }
}

/**
 * USE CASE 2: DISTRIBUTED COUNTER
 * Interview Question: How to implement thread-safe counter?
 */
class DistributedCounter {
    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();
    
    public long increment(String counterName) {
        return counters.computeIfAbsent(counterName, k -> new AtomicLong(0))
                      .incrementAndGet();
    }
    
    public long get(String counterName) {
        AtomicLong counter = counters.get(counterName);
        return counter == null ? 0 : counter.get();
    }
    
    public Map<String, Long> getAllCounters() {
        Map<String, Long> snapshot = new HashMap<>();
        counters.forEach((key, value) -> snapshot.put(key, value.get()));
        return snapshot;
    }
}

/**
 * USE CASE 3: REQUEST RATE LIMITER
 * Common interview question
 */
class RateLimiter {
    private final ConcurrentHashMap<String, Queue<Long>> requestTimestamps = new ConcurrentHashMap<>();
    private final int maxRequests;
    private final long timeWindowMs;
    
    public RateLimiter(int maxRequests, long timeWindowMs) {
        this.maxRequests = maxRequests;
        this.timeWindowMs = timeWindowMs;
    }
    
    public boolean allowRequest(String userId) {
        long now = System.currentTimeMillis();
        
        // computeIfAbsent is atomic
        Queue<Long> timestamps = requestTimestamps.computeIfAbsent(
            userId, 
            k -> new ConcurrentLinkedQueue<>()
        );
        
        // Remove old timestamps
        while (!timestamps.isEmpty() && now - timestamps.peek() > timeWindowMs) {
            timestamps.poll();
        }
        
        // Check if under limit
        if (timestamps.size() < maxRequests) {
            timestamps.offer(now);
            return true;
        }
        
        return false;
    }
}

/**
 * USE CASE 4: SESSION MANAGER
 */
class SessionManager {
    private final ConcurrentHashMap<String, UserSession> sessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleaner = Executors.newScheduledThreadPool(1);
    
    static class UserSession {
        final String userId;
        final long createdAt;
        volatile long lastAccessedAt;
        final ConcurrentHashMap<String, Object> attributes;
        
        UserSession(String userId) {
            this.userId = userId;
            this.createdAt = System.currentTimeMillis();
            this.lastAccessedAt = createdAt;
            this.attributes = new ConcurrentHashMap<>();
        }
        
        void touch() {
            lastAccessedAt = System.currentTimeMillis();
        }
        
        boolean isExpired(long timeoutMs) {
            return System.currentTimeMillis() - lastAccessedAt > timeoutMs;
        }
    }
    
    public SessionManager(long sessionTimeoutMs) {
        // Cleanup expired sessions every minute
        cleaner.scheduleAtFixedRate(() -> {
            sessions.values().removeIf(session -> session.isExpired(sessionTimeoutMs));
        }, 1, 1, TimeUnit.MINUTES);
    }
    
    public UserSession createSession(String userId) {
        String sessionId = UUID.randomUUID().toString();
        UserSession session = new UserSession(userId);
        sessions.put(sessionId, session);
        return session;
    }
    
    public UserSession getSession(String sessionId) {
        UserSession session = sessions.get(sessionId);
        if (session != null) {
            session.touch();
        }
        return session;
    }
    
    public void setAttribute(String sessionId, String key, Object value) {
        UserSession session = sessions.get(sessionId);
        if (session != null) {
            session.attributes.put(key, value);
            session.touch();
        }
    }
}

// ============================================
// PART 5: ADVANCED OPERATIONS (Java 8+)
// ============================================

class AdvancedConcurrentHashMapOperations {
    
    /**
     * INTERVIEW QUESTION: Explain atomic operations in ConcurrentHashMap
     */
    public static void demonstrateAtomicOperations() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        
        // 1. PUT IF ABSENT - atomic check and put
        Integer oldValue = map.putIfAbsent("key1", 100);
        System.out.println("putIfAbsent returned: " + oldValue); // null
        
        oldValue = map.putIfAbsent("key1", 200);
        System.out.println("putIfAbsent returned: " + oldValue); // 100
        
        // 2. COMPUTE IF ABSENT - lazy initialization
        map.computeIfAbsent("key2", k -> {
            System.out.println("Computing value for " + k);
            return k.length();
        });
        
        // 3. COMPUTE IF PRESENT - update existing
        map.computeIfPresent("key1", (k, v) -> v + 50);
        System.out.println("After computeIfPresent: " + map.get("key1")); // 150
        
        // 4. COMPUTE - unconditional compute
        map.compute("key3", (k, v) -> v == null ? 1 : v + 1);
        
        // 5. MERGE - combine old and new values
        map.merge("key1", 10, Integer::sum);
        System.out.println("After merge: " + map.get("key1")); // 160
        
        // 6. REPLACE - atomic replace with check
        boolean replaced = map.replace("key1", 160, 200);
        System.out.println("Replace succeeded: " + replaced);
        
        // 7. REMOVE WITH VALUE CHECK
        boolean removed = map.remove("key1", 200);
        System.out.println("Remove succeeded: " + removed);
    }
    
    /**
     * BULK OPERATIONS - Parallel processing
     */
    public static void demonstrateBulkOperations() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        for (int i = 0; i < 100; i++) {
            map.put("key" + i, i);
        }
        
        // forEach with parallelism threshold
        map.forEach(10, (k, v) -> {
            System.out.println(k + " = " + v);
        });
        
        // Search - returns first match
        String result = map.search(10, (k, v) -> v > 50 ? k : null);
        
        // Reduce - combine all values
        Integer sum = map.reduce(10, 
            (k, v) -> v,           // transformer
            (v1, v2) -> v1 + v2    // reducer
        );
        
        // reduceValues
        Integer maxValue = map.reduceValues(10, Integer::max);
    }
}

// ============================================
// PART 6: COMMON INTERVIEW QUESTIONS & ANSWERS
// ============================================

class InterviewQuestionsAnswers {
    
    /**
     * Q1: Why ConcurrentHashMap doesn't allow null keys/values?
     * 
     * A: In concurrent scenarios, if get() returns null, you can't tell if:
     *    - The key doesn't exist
     *    - The key exists with null value
     *    This ambiguity can lead to race conditions.
     *    
     *    With HashMap (single-threaded), you can use containsKey() to check,
     *    but in concurrent map, between containsKey() and get(), another thread
     *    might remove the entry.
     */
    
    /**
     * Q2: How does size() work in ConcurrentHashMap?
     * 
     * A: - Uses baseCount + sum of counterCells[]
     *    - Distributed counter to avoid contention
     *    - Result is approximate in concurrent scenarios
     *    - More threads updating = more counterCells used
     */
    
    /**
     * Q3: What's the time complexity of operations?
     * 
     * A: - get(): O(1) average, O(log n) worst case (tree)
     *    - put(): O(1) average, O(log n) worst case
     *    - remove(): O(1) average, O(log n) worst case
     *    - Same as HashMap, but thread-safe
     */
    
    /**
     * Q4: When would you use ConcurrentHashMap vs Collections.synchronizedMap?
     * 
     * A: Use ConcurrentHashMap when:
     *    - High concurrency (multiple readers/writers)
     *    - Performance critical
     *    - Null keys/values not needed
     *    
     *    Use synchronizedMap when:
     *    - Need null keys/values
     *    - Wrapping existing HashMap
     *    - Low concurrency
     */
    
    /**
     * Q5: How to iterate ConcurrentHashMap safely?
     * 
     * A: Iterators are fail-safe (weakly consistent)
     *    - Won't throw ConcurrentModificationException
     *    - May or may not reflect concurrent modifications
     *    - Guaranteed to see each element at most once
     */
    public static void demonstrateSafeIteration() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        map.put("A", 1);
        map.put("B", 2);
        map.put("C", 3);
        
        // Safe to modify during iteration
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            if (entry.getValue() == 2) {
                map.remove(entry.getKey()); // No ConcurrentModificationException
            }
        }
    }
}

// ============================================
// MAIN CLASS FOR TESTING
// ============================================

public class ConcurrentHashMapDeepDive {
    public static void main(String[] args) {
        System.out.println("=== ConcurrentHashMap Deep Dive ===\n");
        
        // Test performance comparison
        System.out.println("1. PERFORMANCE COMPARISON:");
        HashMapComparison.demonstratePerformance();
        
        System.out.println("\n2. INTERNAL WORKING:");
        ConcurrentHashMapInternals.explainInternals();
        
        System.out.println("\n3. SIMPLIFIED IMPLEMENTATION TEST:");
        SimplifiedConcurrentHashMap<String, Integer> myMap = new SimplifiedConcurrentHashMap<>();
        myMap.put("key1", 100);
        myMap.put("key2", 200);
        System.out.println("Get key1: " + myMap.get("key1"));
        System.out.println("Size: " + myMap.size());
        
        System.out.println("\n4. ATOMIC OPERATIONS:");
        AdvancedConcurrentHashMapOperations.demonstrateAtomicOperations();
        
        System.out.println("\n5. SAFE ITERATION:");
        InterviewQuestionsAnswers.demonstrateSafeIteration();
        
        System.out.println("\n=== All tests completed ===");
    }
}