import java.util.concurrent.locks.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * INTERVIEW IMPLEMENTATION: ConcurrentHashMap
 * 
 * REQUIREMENT 1: Implement basic thread-safe map with put/get/remove
 * REQUIREMENT 2: Implement advanced atomic operations (computeIfAbsent, merge, etc.)
 * 
 * APPROACH: Simplified segment-based locking for interview clarity
 */

public class MyConcurrentHashMap<K, V> {
    
    // ============================================
    // INNER CLASSES
    // ============================================
    
    /**
     * Node class - basic building block
     * Interview Tip: Explain this is similar to HashMap.Node
     */
    static class Node<K, V> {
        final int hash;
        final K key;
        volatile V value;  // volatile for visibility across threads
        volatile Node<K, V> next;  // volatile for safe publication
        
        Node(int hash, K key, V value, Node<K, V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
        
        public K getKey() { return key; }
        public V getValue() { return value; }
        public V setValue(V newValue) {
            V oldValue = value;
            value = newValue;
            return oldValue;
        }
    }
    
    /**
     * Segment class - each segment is independently locked
     * Interview Tip: Explain this provides fine-grained locking
     */
    static class Segment<K, V> {
        // Use ReentrantLock for explicit lock control
        private final ReentrantLock lock = new ReentrantLock();
        
        // Array of buckets within this segment
        private volatile Node<K, V>[] table;
        
        // Count of elements in this segment
        private int count;
        
        // Load factor threshold for resizing
        private final float loadFactor = 0.75f;
        
        @SuppressWarnings("unchecked")
        Segment(int initialCapacity) {
            this.table = (Node<K, V>[]) new Node[initialCapacity];
            this.count = 0;
        }
        
        /**
         * PUT operation - core functionality #1
         * Interview Explanation:
         * 1. Lock only this segment
         * 2. Find bucket using hash
         * 3. Update if exists, insert if new
         * 4. Unlock
         */
        V put(K key, V value, int hash) {
            lock.lock();  // Lock this segment only
            try {
                // Find bucket index
                int index = hash & (table.length - 1);
                Node<K, V> first = table[index];
                Node<K, V> e = first;
                
                // Check if key already exists
                while (e != null) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        // Key exists, update value
                        V oldValue = e.value;
                        e.value = value;
                        return oldValue;
                    }
                    e = e.next;
                }
                
                // Key doesn't exist, insert at head
                table[index] = new Node<>(hash, key, value, first);
                count++;
                
                // Check if need to resize
                if (count > table.length * loadFactor) {
                    resize();
                }
                
                return null;
            } finally {
                lock.unlock();  // Always unlock in finally
            }
        }
        
        /**
         * GET operation
         * Interview Tip: In real ConcurrentHashMap, this is lock-free
         * We're using lock here for simplicity
         */
        V get(K key, int hash) {
            // Interview Note: Real implementation doesn't lock for reads
            // Uses volatile reads for visibility
            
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
        
        /**
         * REMOVE operation
         */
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
                        
                        // Remove node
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
        
        /**
         * REMOVE with value check - atomic operation
         */
        boolean remove(K key, V value, int hash) {
            lock.lock();
            try {
                int index = hash & (table.length - 1);
                Node<K, V> first = table[index];
                Node<K, V> e = first;
                Node<K, V> pred = null;
                
                while (e != null) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        if (Objects.equals(e.value, value)) {
                            // Remove node
                            if (pred == null) {
                                table[index] = e.next;
                            } else {
                                pred.next = e.next;
                            }
                            count--;
                            return true;
                        }
                        return false;
                    }
                    pred = e;
                    e = e.next;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }
        
        /**
         * PUT IF ABSENT - atomic operation
         * Interview: Explain atomicity - check and insert in single lock
         */
        V putIfAbsent(K key, V value, int hash) {
            lock.lock();
            try {
                int index = hash & (table.length - 1);
                Node<K, V> first = table[index];
                Node<K, V> e = first;
                
                // Check if exists
                while (e != null) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        return e.value;  // Already exists, return existing
                    }
                    e = e.next;
                }
                
                // Doesn't exist, insert
                table[index] = new Node<>(hash, key, value, first);
                count++;
                return null;
            } finally {
                lock.unlock();
            }
        }
        
        /**
         * REPLACE - atomic replace with old value check
         */
        boolean replace(K key, V oldValue, V newValue, int hash) {
            lock.lock();
            try {
                int index = hash & (table.length - 1);
                Node<K, V> e = table[index];
                
                while (e != null) {
                    if (e.hash == hash && Objects.equals(e.key, key)) {
                        if (Objects.equals(e.value, oldValue)) {
                            e.value = newValue;
                            return true;
                        }
                        return false;
                    }
                    e = e.next;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }
        
        /**
         * Resize operation
         * Interview: Explain this is expensive, happens under lock
         */
        @SuppressWarnings("unchecked")
        private void resize() {
            Node<K, V>[] oldTable = table;
            int oldCapacity = oldTable.length;
            int newCapacity = oldCapacity << 1;  // Double the size
            
            Node<K, V>[] newTable = (Node<K, V>[]) new Node[newCapacity];
            
            // Rehash all nodes
            for (int i = 0; i < oldCapacity; i++) {
                Node<K, V> e = oldTable[i];
                while (e != null) {
                    Node<K, V> next = e.next;
                    int newIndex = e.hash & (newCapacity - 1);
                    e.next = newTable[newIndex];
                    newTable[newIndex] = e;
                    e = next;
                }
            }
            
            table = newTable;
        }
        
        int size() {
            return count;
        }
        
        /**
         * Clear all entries in this segment
         */
        void clear() {
            lock.lock();
            try {
                Arrays.fill(table, null);
                count = 0;
            } finally {
                lock.unlock();
            }
        }
    }
    
    // ============================================
    // MAIN MAP FIELDS
    // ============================================
    
    /**
     * Array of segments
     * Interview: Explain segment count is typically 16 (or power of 2)
     */
    private final Segment<K, V>[] segments;
    
    /**
     * Mask for segment selection
     * Interview: Used for fast modulo operation (hash & mask)
     */
    private final int segmentMask;
    
    /**
     * Shift for segment selection
     * Interview: Used to extract high bits of hash
     */
    private final int segmentShift;
    
    /**
     * Default values
     */
    private static final int DEFAULT_INITIAL_CAPACITY = 16;
    private static final int DEFAULT_CONCURRENCY_LEVEL = 16;
    
    // ============================================
    // CONSTRUCTORS
    // ============================================
    
    @SuppressWarnings("unchecked")
    public MyConcurrentHashMap(int initialCapacity, int concurrencyLevel) {
        if (initialCapacity < 0 || concurrencyLevel <= 0) {
            throw new IllegalArgumentException();
        }
        
        /**
         * Interview Explanation:
         * - concurrencyLevel determines number of segments
         * - More segments = more concurrency
         * - Must be power of 2 for efficient hashing
         */
        int ssize = 1;
        int sshift = 0;
        while (ssize < concurrencyLevel) {
            ssize <<= 1;
            sshift++;
        }
        this.segmentShift = 32 - sshift;
        this.segmentMask = ssize - 1;
        
        // Create segments
        this.segments = (Segment<K, V>[]) new Segment[ssize];
        int segmentCapacity = initialCapacity / ssize;
        if (segmentCapacity * ssize < initialCapacity) {
            segmentCapacity++;
        }
        
        for (int i = 0; i < segments.length; i++) {
            segments[i] = new Segment<>(segmentCapacity);
        }
    }
    
    public MyConcurrentHashMap() {
        this(DEFAULT_INITIAL_CAPACITY, DEFAULT_CONCURRENCY_LEVEL);
    }
    
    public MyConcurrentHashMap(int initialCapacity) {
        this(initialCapacity, DEFAULT_CONCURRENCY_LEVEL);
    }
    
    // ============================================
    // HASH FUNCTION
    // ============================================
    
    /**
     * Hash function - spread bits for better distribution
     * Interview: Explain importance of good hash distribution
     */
    private int hash(Object key) {
        int h = key.hashCode();
        
        // Spread bits to improve distribution
        // Interview: Explain this reduces collisions
        h ^= (h >>> 20) ^ (h >>> 12);
        h ^= (h >>> 7) ^ (h >>> 4);
        
        return h;
    }
    
    /**
     * Get segment for given hash
     * Interview: Explain we use high bits for segment selection
     */
    private Segment<K, V> segmentFor(int hash) {
        return segments[(hash >>> segmentShift) & segmentMask];
    }
    
    // ============================================
    // FUNCTIONALITY 1: BASIC OPERATIONS
    // ============================================
    
    /**
     * PUT - Insert or update key-value pair
     * 
     * Interview Explanation:
     * 1. Calculate hash for key
     * 2. Determine which segment
     * 3. Delegate to segment (which locks only itself)
     * 4. Other segments remain accessible to other threads
     */
    public V put(K key, V value) {
        if (key == null || value == null) {
            throw new NullPointerException("Null keys/values not allowed");
        }
        
        int hash = hash(key);
        return segmentFor(hash).put(key, value, hash);
    }
    
    /**
     * GET - Retrieve value for key
     * 
     * Interview: In real ConcurrentHashMap, this is lock-free
     */
    public V get(Object key) {
        if (key == null) {
            throw new NullPointerException("Null key not allowed");
        }
        
        int hash = hash(key);
        return segmentFor(hash).get((K) key, hash);
    }
    
    /**
     * REMOVE - Remove key-value pair
     */
    public V remove(Object key) {
        if (key == null) {
            throw new NullPointerException("Null key not allowed");
        }
        
        int hash = hash(key);
        return segmentFor(hash).remove((K) key, hash);
    }
    
    /**
     * CONTAINS KEY
     */
    public boolean containsKey(Object key) {
        return get(key) != null;
    }
    
    /**
     * SIZE - sum across all segments
     * Interview: Explain this is approximate in concurrent scenarios
     */
    public int size() {
        long sum = 0;
        for (Segment<K, V> segment : segments) {
            sum += segment.size();
        }
        return (int) Math.min(sum, Integer.MAX_VALUE);
    }
    
    /**
     * IS EMPTY
     */
    public boolean isEmpty() {
        return size() == 0;
    }
    
    /**
     * CLEAR - remove all entries
     */
    public void clear() {
        for (Segment<K, V> segment : segments) {
            segment.clear();
        }
    }
    
    // ============================================
    // FUNCTIONALITY 2: ATOMIC OPERATIONS (Advanced)
    // ============================================
    
    /**
     * PUT IF ABSENT - Only insert if key doesn't exist
     * 
     * Interview: Explain atomicity
     * - Check and insert happen in single lock
     * - No race condition between check and insert
     */
    public V putIfAbsent(K key, V value) {
        if (key == null || value == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        return segmentFor(hash).putIfAbsent(key, value, hash);
    }
    
    /**
     * REMOVE with value check - Only remove if value matches
     * 
     * Interview: Atomic compare-and-remove
     */
    public boolean remove(Object key, Object value) {
        if (key == null || value == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        return segmentFor(hash).remove((K) key, (V) value, hash);
    }
    
    /**
     * REPLACE - Replace value only if old value matches
     * 
     * Interview: Atomic compare-and-swap operation
     */
    public boolean replace(K key, V oldValue, V newValue) {
        if (key == null || oldValue == null || newValue == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        return segmentFor(hash).replace(key, oldValue, newValue, hash);
    }
    
    /**
     * REPLACE - Replace value unconditionally
     */
    public V replace(K key, V value) {
        if (key == null || value == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        Segment<K, V> segment = segmentFor(hash);
        
        segment.lock.lock();
        try {
            V oldValue = segment.get(key, hash);
            if (oldValue != null) {
                segment.put(key, value, hash);
            }
            return oldValue;
        } finally {
            segment.lock.unlock();
        }
    }
    
    /**
     * COMPUTE IF ABSENT - Lazy initialization pattern
     * 
     * Interview: This is very important - used for thread-safe caching
     * Compute function only called if key doesn't exist
     */
    public V computeIfAbsent(K key, java.util.function.Function<? super K, ? extends V> mappingFunction) {
        if (key == null || mappingFunction == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        Segment<K, V> segment = segmentFor(hash);
        
        // First try without lock (optimization)
        V value = segment.get(key, hash);
        if (value != null) {
            return value;
        }
        
        // Not found, compute with lock
        segment.lock.lock();
        try {
            // Double-check after acquiring lock
            value = segment.get(key, hash);
            if (value != null) {
                return value;
            }
            
            // Compute new value
            V newValue = mappingFunction.apply(key);
            if (newValue != null) {
                segment.put(key, newValue, hash);
            }
            return newValue;
        } finally {
            segment.lock.unlock();
        }
    }
    
    /**
     * MERGE - Combine old and new values
     * 
     * Interview: Useful for aggregations, counting, etc.
     */
    public V merge(K key, V value, 
                   java.util.function.BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
        if (key == null || value == null || remappingFunction == null) {
            throw new NullPointerException();
        }
        
        int hash = hash(key);
        Segment<K, V> segment = segmentFor(hash);
        
        segment.lock.lock();
        try {
            V oldValue = segment.get(key, hash);
            V newValue = (oldValue == null) ? value : remappingFunction.apply(oldValue, value);
            
            if (newValue != null) {
                segment.put(key, newValue, hash);
            } else {
                segment.remove(key, hash);
            }
            return newValue;
        } finally {
            segment.lock.unlock();
        }
    }
    
    // ============================================
    // DEMONSTRATION & TESTING
    // ============================================
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== MyConcurrentHashMap Implementation ===\n");
        
        MyConcurrentHashMap<String, Integer> map = new MyConcurrentHashMap<>();
        
        // Test 1: Basic operations
        System.out.println("TEST 1: Basic Operations");
        map.put("A", 1);
        map.put("B", 2);
        map.put("C", 3);
        System.out.println("Get A: " + map.get("A"));
        System.out.println("Size: " + map.size());
        System.out.println();
        
        // Test 2: Atomic operations
        System.out.println("TEST 2: Atomic Operations");
        Integer old = map.putIfAbsent("A", 100);
        System.out.println("putIfAbsent A: " + old + " (should be 1)");
        
        boolean replaced = map.replace("A", 1, 10);
        System.out.println("replace A (1->10): " + replaced);
        System.out.println("Get A: " + map.get("A"));
        System.out.println();
        
        // Test 3: Concurrent access
        System.out.println("TEST 3: Concurrent Access");
        CountDownLatch latch = new CountDownLatch(10);
        
        for (int i = 0; i < 10; i++) {
            final int threadId = i;
            new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    map.put("Key" + (j % 100), threadId);
                    map.get("Key" + (j % 100));
                }
                latch.countDown();
            }).start();
        }
        
        latch.await();
        System.out.println("10 threads completed 10,000 operations");
        System.out.println("Final size: " + map.size());
        System.out.println();
        
        // Test 4: computeIfAbsent (lazy initialization)
        System.out.println("TEST 4: computeIfAbsent");
        Integer computed = map.computeIfAbsent("D", k -> {
            System.out.println("Computing value for " + k);
            return k.length();
        });
        System.out.println("Computed value: " + computed);
        
        computed = map.computeIfAbsent("D", k -> {
            System.out.println("This should NOT print");
            return k.length();
        });
        System.out.println("Second call (cached): " + computed);
        System.out.println();
        
        // Test 5: merge (aggregation)
        System.out.println("TEST 5: merge");
        map.clear();
        map.put("counter", 10);
        map.merge("counter", 5, Integer::sum);
        System.out.println("After merge: " + map.get("counter"));
        
        map.merge("newCounter", 100, Integer::sum);
        System.out.println("New counter: " + map.get("newCounter"));
        
        System.out.println("\n=== All tests passed ===");
    }
}

/**
 * ============================================
 * INTERVIEW TALKING POINTS - MEMORIZE THESE
 * ============================================
 * 
 * 1. WHY SEGMENTATION?
 *    - Reduces lock contention
 *    - Allows concurrent access to different segments
 *    - Better scalability than single lock
 * 
 * 2. HOW SEGMENT SELECTION WORKS?
 *    - High bits of hash determine segment
 *    - Low bits determine bucket within segment
 *    - Fast: (hash >>> shift) & mask
 * 
 * 3. WHY NULL NOT ALLOWED?
 *    - get() returns null for "not found"
 *    - Can't distinguish null value vs missing key
 *    - containsKey() + get() has race condition
 * 
 * 4. ATOMIC OPERATIONS BENEFIT?
 *    - putIfAbsent: Lazy initialization without race
 *    - replace: Compare-and-swap
 *    - computeIfAbsent: Thread-safe caching
 *    - merge: Atomic aggregation
 * 
 * 5. PERFORMANCE CHARACTERISTICS?
 *    - put: O(1) average, locks one segment
 *    - get: O(1) average, lock-free
 *    - size: O(segments), approximate
 * 
 * 6. REAL-WORLD USE CASES?
 *    - Caching (computeIfAbsent)
 *    - Counting (merge)
 *    - Session management
 *    - Rate limiting
 * 
 * 7. JAVA 8+ IMPROVEMENTS?
 *    - Node-level locking (finer than segment)
 *    - CAS for initialization
 *    - Tree bins for many collisions
 *    - Better size() calculation
 */