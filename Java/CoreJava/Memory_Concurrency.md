# FAANG Java Interview - Part 1B: Advanced Topics

## 5. MEMORY MANAGEMENT & GARBAGE COLLECTION

### Q14: Explain the JVM memory structure in detail.

**Answer:**

**JVM Memory Areas:**

```
┌─────────────────────────────────────────────────┐
│                  JVM Memory                      │
├─────────────────────────────────────────────────┤
│  1. HEAP (Shared across all threads)            │
│     ├── Young Generation                        │
│     │   ├── Eden Space                          │
│     │   ├── Survivor Space 0 (S0)               │
│     │   └── Survivor Space 1 (S1)               │
│     └── Old Generation (Tenured)                │
│                                                  │
│  2. METASPACE (Java 8+, replaces PermGen)      │
│     ├── Class metadata                          │
│     ├── Method metadata                         │
│     └── Static variables                        │
│                                                  │
│  3. STACK (Per thread)                          │
│     ├── Local variables                         │
│     ├── Method parameters                       │
│     └── Return addresses                        │
│                                                  │
│  4. PC REGISTERS (Per thread)                   │
│                                                  │
│  5. NATIVE METHOD STACK (Per thread)            │
└─────────────────────────────────────────────────┘
```

**Detailed Breakdown:**

**1. HEAP (Garbage Collected)**

**Young Generation (~1/3 of heap):**
- **Eden Space**: New objects allocated here
  - Size: ~80% of Young Gen
  - Objects created with `new` start here
  
- **Survivor Spaces (S0 & S1)**: Objects that survived GC
  - Size: ~10% each
  - Only ONE is active at a time
  - Objects move between S0 ↔ S1 on each minor GC

**Old Generation (~2/3 of heap):**
- **Tenured Space**: Long-lived objects
  - Objects that survived multiple GCs (typically 15 cycles)
  - Large objects may be allocated directly here

**Example of object lifecycle:**
```java
// Object creation flow
public class MemoryDemo {
    public static void main(String[] args) {
        // 1. Created in Eden
        String temp = new String("temp");
        
        // 2. After minor GC, if still referenced, moves to S0
        // 3. After another minor GC, moves to S1
        // 4. After 15 minor GCs, promoted to Old Gen
        
        // Long-lived object
        static String permanent = new String("permanent"); // Eventually in Old Gen
    }
}
```

**2. METASPACE (Java 8+)**
- Stores class metadata (not objects)
- Native memory (not in heap)
- Auto-expands (no more OutOfMemoryError: PermGen space)
- Configured with: `-XX:MetaspaceSize`, `-XX:MaxMetaspaceSize`

**What's stored:**
```java
public class MyClass {
    static int staticVar = 10;        // Metaspace
    int instanceVar = 20;              // Heap (with object)
    
    public void method() {             // Method metadata in Metaspace
        int localVar = 30;             // Stack
    }
}
```

**3. STACK (Per Thread)**
- **Size**: Default 1MB per thread (`-Xss` to configure)
- **Stores**: Local variables, method parameters, return addresses
- **Lifecycle**: Created/destroyed with thread
- **Error**: StackOverflowError when full (deep recursion)

```java
public void recursion(int depth) {
    int localVar = depth;              // Stack
    recursion(depth + 1);              // Each call adds stack frame
}
// Eventually: StackOverflowError
```

**Stack Frame Structure:**
```
Thread Stack:
┌──────────────────────┐
│ method3()            │  ← Current frame
│ - local vars         │
│ - return address     │
├──────────────────────┤
│ method2()            │
│ - local vars         │
├──────────────────────┤
│ method1()            │
│ - local vars         │
├──────────────────────┤
│ main()               │
└──────────────────────┘
```

---

### Q15: How does Garbage Collection work? Explain different GC algorithms.

**Answer:**

**GC Fundamentals:**

**Mark and Sweep Process:**
1. **Mark**: Identify all live objects (reachable from GC roots)
2. **Sweep**: Reclaim memory of unmarked (dead) objects
3. **Compact** (optional): Move objects to reduce fragmentation

**GC Roots** (starting points for marking):
- Local variables in stack
- Static variables
- JNI references
- Active threads

**Minor GC vs Major GC:**

| Type | Scope | Frequency | Duration | Trigger |
|------|-------|-----------|----------|---------|
| **Minor GC** | Young Generation | Frequent | Fast (milliseconds) | Eden full |
| **Major GC** | Old Generation | Rare | Slow (seconds) | Old Gen full |
| **Full GC** | Entire Heap + Metaspace | Very rare | Very slow | Critical |

---

**GC ALGORITHMS:**

**1. Serial GC** (`-XX:+UseSerialGC`)
- **When**: Single CPU, small heaps (<100MB)
- **How**: Single-threaded, stop-the-world
- **Pros**: Simple, low memory overhead
- **Cons**: Pauses entire application

```
Timeline:
App ████ GC █ App ████ GC █ App ████
     Stop     Resume Stop     Resume
```

---

**2. Parallel GC** (`-XX:+UseParallelGC`) - Default before Java 9
- **When**: Multi-CPU, batch processing, throughput-focused
- **How**: Multi-threaded GC, stop-the-world
- **Pros**: High throughput (minimizes GC time)
- **Cons**: Long pause times

```
Timeline:
App ████ GC (Thread1, Thread2, Thread3) █ App ████
     All threads stop for GC
```

**Parameters:**
```bash
-XX:ParallelGCThreads=N     # Number of GC threads
-XX:MaxGCPauseMillis=N      # Target max pause time
-XX:GCTimeRatio=N           # Throughput goal (1/(1+N) time in GC)
```

---

**3. G1 GC (Garbage First)** (`-XX:+UseG1GC`) - Default Java 9+
- **When**: Large heaps (>4GB), low latency requirements
- **How**: Divides heap into regions, prioritizes regions with most garbage
- **Pros**: Predictable pause times, scales to large heaps
- **Cons**: More CPU overhead

**G1 Heap Structure:**
```
┌───┬───┬───┬───┬───┬───┬───┬───┐
│ E │ E │ S │ O │ O │ H │ E │ O │  E = Eden
├───┼───┼───┼───┼───┼───┼───┼───┤  S = Survivor
│ O │ E │ E │ H │ O │ S │ O │ E │  O = Old
├───┼───┼───┼───┼───┼───┼───┼───┤  H = Humongous (>50% region)
│ E │ O │ O │ E │ S │ E │ O │ O │
└───┴───┴───┴───┴───┴───┴───┴───┘
```

**G1 Parameters:**
```bash
-XX:MaxGCPauseMillis=200    # Target pause time (default 200ms)
-XX:G1HeapRegionSize=N      # Region size (1-32MB)
-XX:InitiatingHeapOccupancyPercent=45  # Start concurrent mark
```

**G1 Phases:**
1. Young-only: Minor GC only
2. Concurrent Mark: Mark live objects while app runs
3. Mixed: Collects Young + some Old regions
4. Full GC: Last resort (stop-the-world)

---

**4. ZGC (Z Garbage Collector)** (`-XX:+UseZGC`) - Java 11+
- **When**: Ultra-low latency (<10ms pauses), huge heaps (TB+)
- **How**: Concurrent, region-based, colored pointers
- **Pros**: Sub-10ms pause times regardless of heap size
- **Cons**: Higher memory usage, CPU overhead

**Key Feature: Colored Pointers**
```
64-bit pointer:
┌────────────┬──────────┬────────────────────────┐
│ Unused     │ Metadata │ Object Address         │
│ (16 bits)  │ (4 bits) │ (44 bits)              │
└────────────┴──────────┴────────────────────────┘
             ↑
             Colors (marked, remapped, etc.)
```

**ZGC Parameters:**
```bash
-XX:ZCollectionInterval=N   # GC interval in seconds
-XX:ZAllocationSpikeTolerance=N  # Tolerance for allocation spikes
```

---

**5. Shenandoah GC** (`-XX:+UseShenandoahGC`) - Alternative to ZGC
- **When**: Low latency, works on older Java versions
- **How**: Concurrent compaction
- **Pros**: Low pause times, available in Java 8 (backport)
- **Cons**: Higher CPU usage

---

**COMPARISON TABLE:**

| Algorithm | Pause Time | Throughput | Heap Size | Use Case |
|-----------|------------|------------|-----------|----------|
| **Serial** | High | Low | Small | Single CPU |
| **Parallel** | High | High | Medium | Batch jobs |
| **G1** | Medium | Medium | Large | Balanced |
| **ZGC** | Very Low | Medium | Huge | Real-time |
| **Shenandoah** | Very Low | Medium | Large | Real-time |

---

### Q16: How do you identify and fix memory leaks?

**Answer:**

**Common Memory Leak Scenarios:**

**1. Unclosed Resources**
```java
// BAD - Resource leak
public void readFile(String path) {
    BufferedReader reader = new BufferedReader(new FileReader(path));
    String line = reader.readLine();
    // reader never closed!
}

// GOOD - Try-with-resources
public void readFile(String path) throws IOException {
    try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
        String line = reader.readLine();
    } // Automatically closed
}
```

**2. Static Collections**
```java
// BAD - Grows forever
public class Cache {
    private static Map<String, Object> cache = new HashMap<>();
    
    public static void put(String key, Object value) {
        cache.put(key, value); // Never removed!
    }
}

// GOOD - Use bounded cache or WeakHashMap
public class Cache {
    private static Map<String, Object> cache = 
        new LinkedHashMap<String, Object>(100, 0.75f, true) {
            protected boolean removeEldestEntry(Map.Entry eldest) {
                return size() > 100; // Max 100 entries
            }
        };
}

// Or use WeakHashMap for automatic cleanup
private static Map<String, Object> cache = new WeakHashMap<>();
```

**3. Listeners Not Removed**
```java
// BAD - Listener causes object to stay in memory
public class EventSource {
    private List<EventListener> listeners = new ArrayList<>();
    
    public void addListener(EventListener listener) {
        listeners.add(listener);
    }
    
    // Missing removeListener method!
}

// GOOD - Always provide removal
public class EventSource {
    private List<EventListener> listeners = new ArrayList<>();
    
    public void addListener(EventListener listener) {
        listeners.add(listener);
    }
    
    public void removeListener(EventListener listener) {
        listeners.remove(listener);
    }
}

// BETTER - Use WeakReference
public class EventSource {
    private List<WeakReference<EventListener>> listeners = new ArrayList<>();
    
    public void addListener(EventListener listener) {
        listeners.add(new WeakReference<>(listener));
    }
}
```

**4. Thread Locals Not Cleaned**
```java
// BAD - ThreadLocal leak in thread pools
public class RequestContext {
    private static ThreadLocal<User> currentUser = new ThreadLocal<>();
    
    public static void setUser(User user) {
        currentUser.set(user);
        // Never removed!
    }
}

// GOOD - Always clean up
public class RequestContext {
    private static ThreadLocal<User> currentUser = new ThreadLocal<>();
    
    public static void setUser(User user) {
        currentUser.set(user);
    }
    
    public static void clear() {
        currentUser.remove(); // Important!
    }
}

// Usage in web filter
public void doFilter(ServletRequest req, ServletResponse res) {
    try {
        RequestContext.setUser(getUser(req));
        chain.doFilter(req, res);
    } finally {
        RequestContext.clear(); // Always clean up
    }
}
```

**5. Inner Class References**
```java
// BAD - Non-static inner class holds reference to outer
public class OuterClass {
    private byte[] largeArray = new byte[1000000];
    
    public InnerClass createInner() {
        return new InnerClass();
    }
    
    class InnerClass {
        // Implicitly holds reference to OuterClass!
        // Even if only InnerClass is used, OuterClass can't be GC'd
    }
}

// GOOD - Use static inner class
public class OuterClass {
    private byte[] largeArray = new byte[1000000];
    
    public static class InnerClass {
        // No reference to OuterClass
    }
}
```

---

**DETECTION TOOLS:**

**1. Heap Dump Analysis**
```bash
# Generate heap dump on OutOfMemoryError
java -XX:+HeapDumpOnOutOfMemoryError \
     -XX:HeapDumpPath=/path/to/dump.hprof \
     MyApp

# Manually generate heap dump
jmap -dump:live,format=b,file=heap.hprof <pid>

# Analyze with Eclipse MAT, VisualVM, or jhat
```

**2. Using VisualVM**
```java
// Steps to find memory leak:
// 1. Start app with: java -Xmx512m -Xms512m MyApp
// 2. Open VisualVM, connect to process
// 3. Monitor → Heap → Perform GC multiple times
// 4. If memory doesn't drop, likely a leak
// 5. Profiler → Memory → Take snapshot
// 6. Look for objects with high retained size
// 7. Check GC Roots to see why objects are retained
```

**3. Using JConsole**
```bash
# Connect to running JVM
jconsole <pid>

# Monitor:
# - Memory tab: Watch heap usage over time
# - Perform GC: Force garbage collection
# - Memory pools: Check Eden, Survivor, Old Gen
```

**4. Programmatic Monitoring**
```java
import java.lang.management.*;

public class MemoryMonitor {
    public static void printMemoryUsage() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        System.out.println("Heap Memory:");
        System.out.println("  Init: " + heapUsage.getInit() / 1024 / 1024 + " MB");
        System.out.println("  Used: " + heapUsage.getUsed() / 1024 / 1024 + " MB");
        System.out.println("  Committed: " + heapUsage.getCommitted() / 1024 / 1024 + " MB");
        System.out.println("  Max: " + heapUsage.getMax() / 1024 / 1024 + " MB");
        
        // Check memory pools
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            System.out.println(pool.getName() + ": " + 
                pool.getUsage().getUsed() / 1024 / 1024 + " MB");
        }
    }
    
    // Set up low memory warning
    public static void setupLowMemoryWarning() {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        NotificationEmitter emitter = (NotificationEmitter) memoryBean;
        
        emitter.addNotificationListener((notification, handback) -> {
            if (notification.getType().equals(
                    MemoryNotificationInfo.MEMORY_THRESHOLD_EXCEEDED)) {
                System.err.println("LOW MEMORY WARNING!");
                // Take action: heap dump, alert, etc.
            }
        }, null, null);
        
        // Set threshold at 80% of max
        List<MemoryPoolMXBean> pools = ManagementFactory.getMemoryPoolMXBeans();
        for (MemoryPoolMXBean pool : pools) {
            if (pool.getType() == MemoryType.HEAP && pool.isUsageThresholdSupported()) {
                long maxMemory = pool.getUsage().getMax();
                long warningThreshold = (long) (maxMemory * 0.8);
                pool.setUsageThreshold(warningThreshold);
            }
        }
    }
}
```

---

**LEAK DETECTION PATTERN:**
```java
public class LeakDetector {
    
    // Detect potential leaks by tracking object creation
    private static Map<Class<?>, AtomicLong> objectCounts = new ConcurrentHashMap<>();
    
    public static void trackObject(Object obj) {
        objectCounts.computeIfAbsent(obj.getClass(), k -> new AtomicLong())
                   .incrementAndGet();
    }
    
    public static void releaseObject(Object obj) {
        AtomicLong count = objectCounts.get(obj.getClass());
        if (count != null) {
            count.decrementAndGet();
        }
    }
    
    public static void printStatistics() {
        System.out.println("Object counts:");
        objectCounts.forEach((clazz, count) -> 
            System.out.println(clazz.getName() + ": " + count.get()));
    }
}

// Usage in suspicious class
public class PotentiallyLeaky {
    public PotentiallyLeaky() {
        LeakDetector.trackObject(this);
    }
    
    @Override
    protected void finalize() {
        LeakDetector.releaseObject(this);
    }
}
```

---

## 6. MULTITHREADING & CONCURRENCY

### Q17: Explain the difference between synchronized, ReentrantLock, and ReadWriteLock. When to use each?

**Answer:**

**1. synchronized (Built-in Locking)**

**Characteristics:**
- Simplest to use
- Implicit lock acquisition/release
- JVM-level optimization
- Can't interrupt waiting thread
- No fairness guarantee
- Can't try-lock with timeout

**Types:**

**A. Synchronized Method:**
```java
public class BankAccount {
    private double balance = 1000;
    
    // Locks on 'this'
    public synchronized void withdraw(double amount) {
        if (balance >= amount) {
            balance -= amount;
        }
    }
    
    // Static synchronized - locks on Class object
    public static synchronized void staticMethod() {
        // Code
    }
}
```

**B. Synchronized Block:**
```java
public class BankAccount {
    private double balance = 1000;
    private final Object lock = new Object();
    
    public void withdraw(double amount) {
        synchronized(lock) {  // Lock on specific object
            if (balance >= amount) {
                balance -= amount;
            }
        }
        // Other non-critical code
    }
    
    // Can have multiple locks for fine-grained control
    private final Object balanceLock = new Object();
    private final Object transactionLock = new Object();
    
    public void transfer(BankAccount to, double amount) {
        synchronized(balanceLock) {
            this.balance -= amount;
        }
        synchronized(to.balanceLock) {
            to.balance += amount;
        }
        synchronized(transactionLock) {
            recordTransaction(amount);
        }
    }
}
```

**Pros:**
- Simple syntax
- Automatic lock release (even with exceptions)
- JVM optimizations (biased locking, lock coarsening)

**Cons:**
- No timeout support
- Can't interrupt waiting thread
- No fairness guarantee
- All-or-nothing (can't try-lock)

---

**2. ReentrantLock (Explicit Locking)**

**Characteristics:**
- Explicit lock()/unlock()
- Supports fairness
- Interruptible lock acquisition
- Try-lock with timeout
- More flexible than synchronized

**Basic Usage:**
```java
import java.util.concurrent.locks.ReentrantLock;

public class BankAccount {
    private double balance = 1000;
    private final ReentrantLock lock = new ReentrantLock();
    
    public void withdraw(double amount) {
        lock.lock();
        try {
            if (balance >= amount) {
                balance -= amount;
            }
        } finally {
            lock.unlock(); // MUST be in finally!
        }
    }
}
```

**Advanced Features:**

**A. Try-Lock with Timeout:**
```java
public boolean tryWithdraw(double amount, long timeoutMs) {
    try {
        if (lock.tryLock(timeoutMs, TimeUnit.MILLISECONDS)) {
            try {
                if (balance >= amount) {
                    balance -= amount;
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        } else {
            System.out.println("Could not acquire lock within timeout");
            return false;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return false;
    }
}
```

**B. Fair Lock (FIFO ordering):**
```java
// Fair lock - threads acquire lock in order they requested
private final ReentrantLock fairLock = new ReentrantLock(true);

public void processRequest() {
    fairLock.lock();
    try {
        // First-come, first-served
    } finally {
        fairLock.unlock();
    }
}
```

**C. Interruptible Lock:**
```java
public void processWithInterrupt() throws InterruptedException {
    lock.lockInterruptibly(); // Can be interrupted while waiting
    try {
        // Process
    } finally {
        lock.unlock();
    }
}
```

**D. Condition Variables (like wait/notify but more powerful):**
```java
import java.util.concurrent.locks.Condition;

public class BoundedBuffer<T> {
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();
    private final Object[] items = new Object[100];
    private int putIndex, takeIndex, count;
    
    public void put(T item) throws InterruptedException {
        lock.lock();
        try {
            while (count == items.length) {
                notFull.await(); // Wait until not full
            }
            items[putIndex] = item;
            if (++putIndex == items.length) putIndex = 0;
            count++;
            notEmpty.signal(); // Notify waiting takers
        } finally {
            lock.unlock();
        }
    }
    
    public T take() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0) {
                notEmpty.await(); // Wait until not empty
            }
            Object item = items[takeIndex];
            if (++takeIndex == items.length) takeIndex = 0;
            count--;
            notFull.signal(); // Notify waiting putters
            return (T) item;
        } finally {
            lock.unlock();
        }
    }
}
```

**Pros:**
- Timeout support
- Interruptible
- Fairness option
- Multiple condition variables
- Try-lock capability

**Cons:**
- Must manually unlock (easy to forget)
- More verbose
- Slight performance overhead vs synchronized

---

**3. ReadWriteLock (Read-Write Optimization)**

**Concept:**
- Multiple readers can hold lock simultaneously
- Only one writer can hold lock
- Writer excludes all readers and other writers

**Perfect for:**
- Read-heavy workloads
- Caching
- Configuration management

**Implementation:**
```java
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class CachedData {
    private final Map<String, String> cache = new HashMap<>();
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();
    
    // Multiple threads can read simultaneously
    public String get(String key) {
        readLock.lock();
        try {
            return cache.get(key);
        } finally {
            readLock.unlock();
        }
    }
    
    // Only one thread can write
    public void put(String key, String value) {
        writeLock.lock();
        try {
            cache.put(key, value);
        } finally {
            writeLock.unlock();
        }
    }
    
    // Pattern: Check with read, upgrade to write if needed
    public String computeIfAbsent(String key, Function<String, String> compute) {
        // First try with read lock
        readLock.lock();
        try {
            String value = cache.get(key);
            if (value != null) {
                return value;
            }
        } finally {
            readLock.unlock();
        }
        
        // Not found, acquire write lock
        writeLock.lock();
        try {
            // Double-check (another thread might have added it)
            String value = cache.get(key);
            if (value == null) {
                value = compute.apply(key);
                cache.put(key, value);
            }
            return value;
        } finally {
            writeLock.unlock();
        }
    }
}
```

**Advanced: Lock Downgrading (write → read)**
```java
public class DataProcessor {
    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private volatile boolean dataReady = false;
    
    public void processData() {
        rwLock.writeLock().lock();
        try {
            // Update data
            performUpdate();
            dataReady = true;
            
            // Downgrade to read lock
            rwLock.readLock().lock(); // Acquire read before releasing write
        } finally {
            rwLock.writeLock().unlock(); // Release write
        }
        
        try {
            // Now only holding read lock
            useData();
        } finally {
            rwLock.readLock().unlock();
        }
    }
}
```

**Pros:**
- Better concurrency for read-heavy workloads
- Multiple readers don't block each other

**Cons:**
- More complex
- Potential starvation (readers can starve writers)
- Overhead when read/write ratio is balanced

---

**COMPARISON:**

| Feature | synchronized | ReentrantLock | ReadWriteLock |
|---------|-------------|---------------|---------------|
| **Ease of use** | ⭐⭐⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐ |
| **Timeout** | ❌ | ✅ | ✅ |
| **Interruptible** | ❌ | ✅ | ✅ |
| **Fairness** | ❌ | ✅ | ✅ |
| **Try-lock** | ❌ | ✅ | ✅ |
| **Read concurrency** | ❌ | ❌ | ✅ |
| **Performance** | Fast | Slightly slower | Fast for reads |

**WHEN TO USE:**

**synchronized:**
- Simple locking needs
- Short critical sections
- When you don't need advanced features

**ReentrantLock:**
- Need timeout
- Need fairness
- Need to interrupt waiting threads
- Complex lock acquisition logic

**ReadWriteLock:**
- Read-heavy workloads (90%+ reads)
- Caching scenarios
- Configuration management
- Expensive read operations

---

### Q18: Explain happens-before relationship and memory visibility.

**Answer:**

**The Problem: Memory Visibility**

In multi-threaded programs, changes made by one thread may not be visible to others due to:
1. CPU caches
2. Compiler optimizations
3. Out-of-order execution

**Example of the problem:**
```java
public class VisibilityProblem {
    private boolean flag = false;
    private int value = 0;
    
    // Thread 1
    public void writer() {
        value = 42;      // (1)
        flag = true;     // (2)
    }
    
    // Thread 2
    public void reader() {
        if (flag) {      // (3)
            // Might see value = 0!  (4)
            System.out.println(value);
        }
    }
}
```

**Why can Thread 2 see value = 0?**
- Thread 1's changes might be in CPU cache, not main memory
- Thread 2 might read from its own cache
- No guarantee of ordering without synchronization

---

**The Solution: Happens-Before Relationship**

**Definition:** If action A happens-before action B, then:
1. Changes made by A are visible to B
2. A is ordered before B

**Happens-Before Rules:**

**1. Program Order Rule:**
Within a thread, each action happens-before every action that comes later in program order.

```java
int a = 1;  // (1)
int b = 2;  // (2)
// (1) happens-before (2)
```

**2. Monitor Lock Rule (synchronized):**
An unlock on a monitor happens-before every subsequent lock on that monitor.

```java
synchronized(lock) {
    x = 1;  // (1)
}  // unlock - (2)

synchronized(lock) {  // lock - (3)
    // Sees x = 1  // (4)
}
// (1) happens-before (2) happens-before (3) happens-before (4)
```

**3. Volatile Variable Rule:**
A write to a volatile field happens-before every subsequent read of that field.

```java
volatile boolean flag = false;

// Thread 1
flag = true;  // (1) - write to volatile

// Thread 2
if (flag) {   // (2) - read from volatile
    // (1) happens-before (2)
}
```

**4. Thread Start Rule:**
A call to Thread.start() happens-before any action in the started thread.

```java
int x = 0;
Thread t = new Thread(() -> {
    // Guaranteed to see x = 42
    System.out.println(x);
});
x = 42;        // (1)
t.start();     // (2) - happens-before everything in thread t
// (1) happens-before (2) happens-before thread t's actions
```

**5. Thread Termination Rule:**
Any action in a thread happens-before any other thread detects that thread has terminated.

```java
Thread t = new Thread(() -> {
    x = 42;    // (1)
});  // (2) - thread terminates
t.start();
t.join();      // (3) - detects termination
// Guaranteed to see x = 42  // (4)
// (1) happens-before (2) happens-before (3) happens-before (4)
```

**6. Interruption Rule:**
A thread calling interrupt() on another thread happens-before the interrupted thread detects the interruption.

**7. Finalizer Rule:**
The end of a constructor happens-before the start of the finalizer.

**8. Transitivity:**
If A happens-before B, and B happens-before C, then A happens-before C.

---

**PRACTICAL EXAMPLES:**

**Example 1: Using volatile for flags**
```java
public class Task {
    private volatile boolean done = false;
    private int result = 0;
    
    // Thread 1
    public void execute() {
        result = compute();  // (1)
        done = true;         // (2) - volatile write
    }
    
    // Thread 2
    public void checkResult() {
        if (done) {          // (3) - volatile read
            // GUARANTEED to see updated result
            System.out.println(result);  // (4)
        }
    }
    
    // Happens-before chain:
    // (1) -> (2) [program order]
    // (2) -> (3) [volatile rule]
    // (3) -> (4) [program order]
    // Therefore: (1) -> (4) [transitivity]
}
```

**Example 2: Safe Publication via volatile**
```java
public class SafePublication {
    private static volatile Resource resource;
    
    // Thread 1
    public static void initialize() {
        Resource r = new Resource();
        r.setValue(42);      // (1)
        resource = r;        // (2) - volatile write
    }
    
    // Thread 2
    public static void use() {
        Resource r = resource;  // (3) - volatile read
        if (r != null) {
            // GUARANTEED to see r.value = 42  // (4)
            System.out.println(r.getValue());
        }
    }
}
```

**Example 3: Double-Checked Locking (Correct)**
```java
public class Singleton {
    private static volatile Singleton instance;  // Must be volatile!
    
    public static Singleton getInstance() {
        if (instance == null) {              // (1) First check (no lock)
            synchronized (Singleton.class) {  // (2)
                if (instance == null) {       // (3) Second check (with lock)
                    instance = new Singleton();  // (4)
                }
            }
        }
        return instance;  // (5)
    }
}

// Without volatile, (5) might see partially constructed object!
// With volatile: (4) happens-before (5)
```

---

**MEMORY BARRIERS:**

Volatile writes and reads insert memory barriers:

```
Before volatile write:  StoreStore barrier
Volatile write
After volatile write:   StoreLoad barrier

Before volatile read:   LoadLoad barrier
Volatile read
After volatile read:    LoadStore barrier
```

**What barriers do:**
- **StoreStore**: All stores before barrier complete before stores after
- **LoadLoad**: All loads before barrier complete before loads after
- **StoreLoad**: All stores before barrier complete before loads after
- **LoadStore**: All loads before barrier complete before stores after

---

### Q19: What is the ABA problem? How do you solve it?

**Answer:**

**The ABA Problem:**

Occurs in lock-free algorithms using Compare-And-Swap (CAS).

**Scenario:**
1. Thread 1 reads value A
2. Thread 2 changes A → B → A
3. Thread 1's CAS succeeds (thinks nothing changed)
4. But the state actually changed!

**Real Example: Stack Implementation**

```java
// Lock-free stack with ABA problem
class Node {
    Object value;
    Node next;
}

class Stack {
    AtomicReference<Node> head = new AtomicReference<>();
    
    public void push(Object value) {
        Node newNode = new Node();
        newNode.value = value;
        
        Node oldHead;
        do {
            oldHead = head.get();
            newNode.next = oldHead;
        } while (!head.compareAndSet(oldHead, newNode));
    }
    
    public Object pop() {
        Node oldHead;
        Node newHead;
        do {
            oldHead = head.get();
            if (oldHead == null) return null;
            newHead = oldHead.next;
        } while (!head.compareAndSet(oldHead, newHead));  // ABA HERE!
        return oldHead.value;
    }
}
```

**The Problem Scenario:**
```
Initial: head -> A -> B -> C

Thread 1: Reads head (A), about to pop
Thread 2: Pop A, Pop B, Push A
Result: head -> A -> C

Thread 1: CAS succeeds (head still A!)
But now: head -> C (B is lost!)
```

**SOLUTIONS:**

**Solution 1: AtomicStampedReference (Version Number)**
```java
class SafeStack {
    AtomicStampedReference<Node> head = 
        new AtomicStampedReference<>(null, 0);
    
    public void push(Object value) {
        Node newNode = new Node();
        newNode.value = value;
        
        int[] stampHolder = new int[1];
        Node oldHead;
        do {
            oldHead = head.get(stampHolder);
            int stamp = stampHolder[0];
            newNode.next = oldHead;
        } while (!head.compareAndSet(
            oldHead, newNode, stamp, stamp + 1));  // Increment version
    }
    
    public Object pop() {
        int[] stampHolder = new int[1];
        Node oldHead;
        Node newHead;
        do {
            oldHead = head.get(stampHolder);
            if (oldHead == null) return null;
            int stamp = stampHolder[0];
            newHead = oldHead.next;
        } while (!head.compareAndSet(
            oldHead, newHead, stamp, stamp + 1));
        return oldHead.value;
    }
}
```

**How it works:**
- Each update increments a version stamp
- CAS checks both value AND stamp
- Even if value returns to A, stamp is different

**Solution 2: AtomicMarkableReference (Boolean Flag)**
```java
class MarkedStack {
    AtomicMarkableReference<Node> head = 
        new AtomicMarkableReference<>(null, false);
    
    public Object pop() {
        boolean[] markHolder = new boolean[1];
        Node oldHead;
        Node newHead;
        do {
            oldHead = head.get(markHolder);
            if (oldHead == null) return null;
            newHead = oldHead.next;
            // Toggle mark on each operation
        } while (!head.compareAndSet(
            oldHead, newHead, markHolder[0], !markHolder[0]));
        return oldHead.value;
    }
}
```

**Solution 3: Hazard Pointers (Advanced)**
```java
class HazardPointer {
    // Mark nodes that are being accessed
    // Prevent reuse until safe
    ThreadLocal<Set<Node>> hazardNodes = 
        ThreadLocal.withInitial(HashSet::new);
    
    public Object pop() {
        Node node;
        do {
            node = head.get();
            hazardNodes.get().add(node);  // Mark as in-use
            
            // Verify node is still valid
            if (node != head.get()) continue;
            
            // Proceed with pop
        } while (!head.compareAndSet(node, node.next));
        
        hazardNodes.get().remove(node);
        return node.value;
    }
}
```

---

### Q20: Explain CompletableFuture with complex examples.

**Answer:**

**CompletableFuture:** Represents an asynchronous computation that will complete in the future. Supports functional-style composition.

**BASIC OPERATIONS:**

**1. Creating CompletableFuture**
```java
// Manual completion
CompletableFuture<String> future = new CompletableFuture<>();
future.complete("Result");  // Complete with value
future.completeExceptionally(new Exception());  // Complete with error

// From supplier (async)
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
    // Runs in ForkJoinPool.commonPool()
    return "Result from background thread";
});

// From runnable (no return value)
CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
    System.out.println("Background task");
});

// With custom executor
ExecutorService executor = Executors.newFixedThreadPool(10);
CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> 
    "Result", executor);
```

**2. Chaining Operations**
```java
CompletableFuture<String> result = CompletableFuture
    .supplyAsync(() -> "Hello")
    .thenApply(s -> s + " World")           // Transform
    .thenApply(String::toUpperCase);        // Transform again

result.thenAccept(System.out::println);     // HELLO WORLD
```

**ADVANCED PATTERNS:**

**Pattern 1: Parallel API Calls**
```java
class UserService {
    public CompletableFuture<User> getUser(Long id) {
        return CompletableFuture.supplyAsync(() -> {
            // Database call
            return userRepository.findById(id);
        });
    }
    
    public CompletableFuture<List<Order>> getOrders(Long userId) {
        return CompletableFuture.supplyAsync(() -> {
            return orderRepository.findByUserId(userId);
        });
    }
    
    public CompletableFuture<Profile> getProfile(Long userId) {
        return CompletableFuture.supplyAsync(() -> {
            return profileRepository.findByUserId(userId);
        });
    }
    
    // Combine all three parallel calls
    public CompletableFuture<UserDetails> getUserDetails(Long userId) {
        CompletableFuture<User> userFuture = getUser(userId);
        CompletableFuture<List<Order>> ordersFuture = getOrders(userId);
        CompletableFuture<Profile> profileFuture = getProfile(userId);
        
        return CompletableFuture.allOf(userFuture, ordersFuture, profileFuture)
            .thenApply(v -> new UserDetails(
                userFuture.join(),
                ordersFuture.join(),
                profileFuture.join()
            ));
    }
}
```

**Pattern 2: Fallback Chain**
```java
public CompletableFuture<String> getData(String id) {
    return getFromCache(id)
        .exceptionally(ex -> null)
        .thenCompose(cached -> {
            if (cached != null) {
                return CompletableFuture.completedFuture(cached);
            }
            return getFromDatabase(id);
        })
        .exceptionally(ex -> null)
        .thenCompose(dbData -> {
            if (dbData != null) {
                return CompletableFuture.completedFuture(dbData);
            }
            return getFromExternalAPI(id);
        })
        .exceptionally(ex -> "Default value");
}
```

**Pattern 3: Timeout Handling (Java 9+)**
```java
CompletableFuture<String> result = CompletableFuture
    .supplyAsync(() -> slowOperation())
    .orTimeout(5, TimeUnit.SECONDS)  // Fail if takes >5s
    .exceptionally(ex -> {
        if (ex instanceof TimeoutException) {
            return "Operation timed out";
        }
        return "Error: " + ex.getMessage();
    });

// Or with default value
CompletableFuture<String> result = CompletableFuture
    .supplyAsync(() -> slowOperation())
    .completeOnTimeout("Default", 5, TimeUnit.SECONDS);
```

**Pattern 4: Dependent Operations**
```java
// Sequential dependency: B depends on A
CompletableFuture<Integer> future = CompletableFuture
    .supplyAsync(() -> 10)
    .thenCompose(x -> CompletableFuture.supplyAsync(() -> x * 2))
    .thenCompose(x -> CompletableFuture.supplyAsync(() -> x + 5));
// Result: 25

// Both dependencies: C depends on both A and B
CompletableFuture<Integer> futureA = CompletableFuture.supplyAsync(() -> 10);
CompletableFuture<Integer> futureB = CompletableFuture.supplyAsync(() -> 20);

CompletableFuture<Integer> combined = futureA.thenCombine(futureB, 
    (a, b) -> a + b);
// Result: 30

// Either dependency: Use result of whichever completes first
CompletableFuture<String> fast = CompletableFuture
    .supplyAsync(() -> {
        sleep(100);
        return "Fast";
    });

CompletableFuture<String> slow = CompletableFuture
    .supplyAsync(() -> {
        sleep(1000);
        return "Slow";
    });

CompletableFuture<String> either = fast.applyToEither(slow, 
    result -> result.toUpperCase());
// Result: "FAST"
```

**Pattern 5: Complex Error Handling**
```java
public class PaymentService {
    public CompletableFuture<PaymentResult> processPayment(Payment payment) {
        return validatePayment(payment)
            .thenCompose(valid -> {
                if (!valid) {
                    return CompletableFuture.failedFuture(
                        new ValidationException("Invalid payment"));
                }
                return chargeCard(payment);
            })
            .thenCompose(charged -> updateDatabase(charged))
            .thenCompose(updated -> sendConfirmationEmail(updated))
            .handle((result, exception) -> {
                if (exception != null) {
                    // Log error
                    logger.error("Payment failed", exception);
                    
                    // Different handling for different exceptions
                    if (exception instanceof ValidationException) {
                        return PaymentResult.invalid();
                    } else if (exception instanceof CardDeclinedException) {
                        return PaymentResult.declined();
                    } else {
                        return PaymentResult.error();
                    }
                }
                return result;
            })
            .whenComplete((result, exception) -> {
                // Always executed (like finally)
                cleanup();
            });
    }
}
```

**Pattern 6: Multiple Futures - All vs Any**
```java
// Wait for all to complete
List<CompletableFuture<String>> futures = urls.stream()
    .map(url -> CompletableFuture.supplyAsync(() -> fetch(url)))
    .collect(Collectors.toList());

CompletableFuture<Void> allOf = CompletableFuture.allOf(
    futures.toArray(new CompletableFuture[0]));

CompletableFuture<List<String>> allResults = allOf
    .thenApply(v -> futures.stream()
        .map(CompletableFuture::join)
        .collect(Collectors.toList()));

// Use first completed result
CompletableFuture<Object> any = CompletableFuture.anyOf(
    futures.toArray(new CompletableFuture[0]));

any.thenAccept(firstResult -> 
    System.out.println("First result: " + firstResult));
```

**Pattern 7: Circuit Breaker**
```java
public class CircuitBreaker {
    private AtomicInteger failureCount = new AtomicInteger(0);
    private AtomicBoolean open = new AtomicBoolean(false);
    private static final int THRESHOLD = 5;
    
    public <T> CompletableFuture<T> execute(Supplier<CompletableFuture<T>> operation) {
        if (open.get()) {
            return CompletableFuture.failedFuture(
                new CircuitOpenException("Circuit breaker is OPEN"));
        }
        
        return operation.get()
            .whenComplete((result, exception) -> {
                if (exception != null) {
                    int failures = failureCount.incrementAndGet();
                    if (failures >= THRESHOLD) {
                        open.set(true);
                        scheduleCircuitReset();
                    }
                } else {
                    failureCount.set(0);
                }
            });
    }
    
    private void scheduleCircuitReset() {
        CompletableFuture.delayedExecutor(30, TimeUnit.SECONDS)
            .execute(() -> {
                open.set(false);
                failureCount.set(0);
            });
    }
}
```

**REAL-WORLD EXAMPLE: E-commerce Checkout**
```java
public class CheckoutService {
    
    public CompletableFuture<CheckoutResult> checkout(Cart cart, User user) {
        // 1. Parallel validation
        CompletableFuture<Void> validationFuture = CompletableFuture.allOf(
            validateInventory(cart),
            validatePaymentMethod(user),
            validateShippingAddress(user)
        );
        
        return validationFuture
            // 2. Reserve inventory
            .thenCompose(v -> reserveInventory(cart))
            // 3. Process payment
            .thenCompose(reservation -> processPayment(cart, user)
                .thenApply(payment -> new Pair<>(reservation, payment)))
            // 4. Create order
            .thenCompose(pair -> createOrder(cart, user, pair.payment))
            // 5. Parallel post-processing
            .thenCompose(order -> CompletableFuture.allOf(
                    sendConfirmationEmail(user, order),
                    updateInventory(order),
                    notifyWarehouse(order)
                ).thenApply(v -> order))
            // 6. Return result
            .thenApply(CheckoutResult::success)
            // 7. Handle any errors and rollback
            .exceptionally(ex -> {
                rollbackTransaction(cart, user);
                return CheckoutResult.failure(ex.getMessage());
            })
            // 8. Timeout after 30 seconds
            .orTimeout(30, TimeUnit.SECONDS)
            .exceptionally(ex -> {
                if (ex instanceof TimeoutException) {
                    return CheckoutResult.timeout();
                }
                return CheckoutResult.failure(ex.getMessage());
            });
    }
}
```

---

This covers the critical FAANG-level deep dive into Part 1 topics. Would you like me to create Part 2 covering Design Patterns, Collections, Generics, and remaining advanced topics?