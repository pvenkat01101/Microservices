// ===============================================
// COLLECTIONS FRAMEWORK DEEP DIVE & PRACTICE
// ===============================================

import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.*;

// ===============================================
// 1. CUSTOM COLLECTION IMPLEMENTATION
// ===============================================

// Implement a simple ArrayList from scratch
class MyArrayList<E> implements Iterable<E> {
    private Object[] elements;
    private int size;
    private static final int DEFAULT_CAPACITY = 10;
    
    public MyArrayList() {
        elements = new Object[DEFAULT_CAPACITY];
        size = 0;
    }
    
    public void add(E element) {
        ensureCapacity();
        elements[size++] = element;
    }
    
    @SuppressWarnings("unchecked")
    public E get(int index) {
        checkIndex(index);
        return (E) elements[index];
    }
    
    public E remove(int index) {
        checkIndex(index);
        @SuppressWarnings("unchecked")
        E removed = (E) elements[index];
        
        // Shift elements left
        int numMoved = size - index - 1;
        if (numMoved > 0) {
            System.arraycopy(elements, index + 1, elements, index, numMoved);
        }
        elements[--size] = null; // Clear reference
        return removed;
    }
    
    public int size() {
        return size;
    }
    
    private void ensureCapacity() {
        if (size == elements.length) {
            int newCapacity = elements.length * 2;
            elements = Arrays.copyOf(elements, newCapacity);
        }
    }
    
    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
    }
    
    @Override
    public Iterator<E> iterator() {
        return new Iterator<E>() {
            private int currentIndex = 0;
            
            @Override
            public boolean hasNext() {
                return currentIndex < size;
            }
            
            @Override
            @SuppressWarnings("unchecked")
            public E next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return (E) elements[currentIndex++];
            }
        };
    }
}

// ===============================================
// 2. LRU CACHE IMPLEMENTATION
// ===============================================

class LRUCache<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;
    
    public LRUCache(int capacity) {
        // accessOrder = true for LRU behavior
        super(capacity, 0.75f, true);
        this.capacity = capacity;
    }
    
    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }
    
    public static void demo() {
        LRUCache<String, String> cache = new LRUCache<>(3);
        
        cache.put("A", "Value A");
        cache.put("B", "Value B");
        cache.put("C", "Value C");
        System.out.println("Cache after adding A, B, C: " + cache);
        
        cache.get("A"); // Access A (moves to end)
        cache.put("D", "Value D"); // Should evict B (least recently used)
        System.out.println("After accessing A and adding D: " + cache);
        
        cache.put("E", "Value E"); // Should evict C
        System.out.println("After adding E: " + cache);
    }
}

// ===============================================
// 3. HASHMAP INTERNALS UNDERSTANDING
// ===============================================

class HashMapInternals {
    
    static class Person {
        private final String name;
        private final int age;
        
        Person(String name, int age) {
            this.name = name;
            this.age = age;
        }
        
        // Proper hashCode implementation
        @Override
        public int hashCode() {
            return Objects.hash(name, age);
        }
        
        // Proper equals implementation
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            Person person = (Person) obj;
            return age == person.age && Objects.equals(name, person.name);
        }
        
        @Override
        public String toString() {
            return name + "(" + age + ")";
        }
    }
    
    static class BadHashPerson {
        private final String name;
        private final int age;
        
        BadHashPerson(String name, int age) {
            this.name = name;
            this.age = age;
        }
        
        // Bad hashCode - always returns same value (causes collisions)
        @Override
        public int hashCode() {
            return 1;
        }
        
        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            BadHashPerson person = (BadHashPerson) obj;
            return age == person.age && Objects.equals(name, person.name);
        }
    }
    
    public static void demonstrateHashMapBehavior() {
        // Good hashCode distribution
        Map<Person, String> goodMap = new HashMap<>();
        for (int i = 0; i < 1000; i++) {
            goodMap.put(new Person("Person" + i, 20 + i % 50), "Value" + i);
        }
        
        // Bad hashCode (all collisions)
        Map<BadHashPerson, String> badMap = new HashMap<>();
        for (int i = 0; i < 1000; i++) {
            badMap.put(new BadHashPerson("Person" + i, 20 + i % 50), "Value" + i);
        }
        
        // Performance comparison
        long start = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            goodMap.get(new Person("Person" + i, 20 + i % 50));
        }
        long goodTime = System.nanoTime() - start;
        
        start = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            badMap.get(new BadHashPerson("Person" + i, 20 + i % 50));
        }
        long badTime = System.nanoTime() - start;
        
        System.out.println("Good hashCode lookup time: " + goodTime + " ns");
        System.out.println("Bad hashCode lookup time: " + badTime + " ns");
        System.out.println("Performance ratio: " + (badTime / (double) goodTime) + "x slower");
    }
}

// ===============================================
// 4. TREEMAP & NAVIGABLE MAP
// ===============================================

class TreeMapExamples {
    
    record Stock(String symbol, double price, LocalDateTime timestamp) 
        implements Comparable<Stock> {
        
        @Override
        public int compareTo(Stock other) {
            return this.timestamp.compareTo(other.timestamp);
        }
    }
    
    public static void demonstrateNavigableMap() {
        NavigableMap<Integer, String> scores = new TreeMap<>();
        
        scores.put(85, "Alice");
        scores.put(92, "Bob");
        scores.put(78, "Charlie");
        scores.put(95, "Diana");
        scores.put(88, "Eve");
        
        System.out.println("All scores: " + scores);
        System.out.println("Highest score: " + scores.lastEntry());
        System.out.println("Lowest score: " + scores.firstEntry());
        System.out.println("Scores >= 88: " + scores.tailMap(88));
        System.out.println("Scores < 90: " + scores.headMap(90));
        System.out.println("Scores 80-90: " + scores.subMap(80, 90));
        
        // Ceiling and floor
        System.out.println("Ceiling of 87: " + scores.ceilingEntry(87));
        System.out.println("Floor of 87: " + scores.floorEntry(87));
        
        // Higher and lower
        System.out.println("Higher than 88: " + scores.higherEntry(88));
        System.out.println("Lower than 88: " + scores.lowerEntry(88));
        
        // Descending map
        System.out.println("Descending: " + scores.descendingMap());
    }
    
    // Custom comparator
    public static void customComparator() {
        // Sort by string length, then alphabetically
        NavigableMap<String, Integer> words = new TreeMap<>(
            Comparator.comparing(String::length)
                      .thenComparing(Comparator.naturalOrder())
        );
        
        words.put("apple", 1);
        words.put("pie", 2);
        words.put("banana", 3);
        words.put("cat", 4);
        words.put("dog", 5);
        
        System.out.println("Sorted by length then alphabetically: " + words);
    }
}

// ===============================================
// 5. CONCURRENT COLLECTIONS
// ===============================================

class ConcurrentCollectionsDemo {
    
    // ConcurrentHashMap advanced operations
    public static void demonstrateConcurrentHashMap() {
        ConcurrentHashMap<String, Integer> map = new ConcurrentHashMap<>();
        
        // Atomic operations
        map.put("A", 1);
        map.put("B", 2);
        
        // putIfAbsent - atomic operation
        Integer previous = map.putIfAbsent("A", 10);
        System.out.println("putIfAbsent returned: " + previous); // Returns 1
        
        // computeIfAbsent - lazy initialization
        map.computeIfAbsent("C", key -> {
            System.out.println("Computing value for " + key);
            return key.length();
        });
        
        // computeIfPresent - update existing
        map.computeIfPresent("A", (key, value) -> value * 10);
        
        // merge - combine values
        map.merge("D", 5, Integer::sum); // Insert 5
        map.merge("D", 3, Integer::sum); // Add 3 to existing
        
        System.out.println("Final map: " + map);
        
        // Parallel operations
        ConcurrentHashMap<String, Integer> largeMap = new ConcurrentHashMap<>();
        for (int i = 0; i < 10000; i++) {
            largeMap.put("Key" + i, i);
        }
        
        // Parallel forEach
        largeMap.forEachValue(100, value -> {
            // Process in parallel with parallelism threshold of 100
            if (value % 1000 == 0) {
                System.out.println("Processing: " + value);
            }
        });
        
        // Parallel search
        String found = largeMap.search(100, (key, value) -> 
            value > 5000 ? key : null
        );
        System.out.println("Found key with value > 5000: " + found);
        
        // Parallel reduce
        int sum = largeMap.reduceValues(100, Integer::sum);
        System.out.println("Sum of all values: " + sum);
    }
    
    // CopyOnWriteArrayList for read-heavy scenarios
    public static void demonstrateCopyOnWrite() throws InterruptedException {
        CopyOnWriteArrayList<String> list = new CopyOnWriteArrayList<>();
        
        // Writer thread
        Thread writer = new Thread(() -> {
            for (int i = 0; i < 5; i++) {
                list.add("Item-" + i);
                System.out.println("Added: Item-" + i);
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        
        // Reader threads (concurrent reads without blocking)
        Thread reader1 = new Thread(() -> {
            for (int i = 0; i < 10; i++) {
                System.out.println("Reader1 sees: " + list);
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        
        writer.start();
        reader1.start();
        
        writer.join();
        reader1.join();
    }
    
    // BlockingQueue variants
    public static void demonstrateBlockingQueues() throws InterruptedException {
        // Priority queue - elements ordered by priority
        PriorityBlockingQueue<Integer> priorityQueue = 
            new PriorityBlockingQueue<>(10, Comparator.reverseOrder());
        
        priorityQueue.addAll(Arrays.asList(3, 1, 4, 1, 5, 9, 2, 6));
        System.out.print("Priority queue poll order: ");
        while (!priorityQueue.isEmpty()) {
            System.out.print(priorityQueue.poll() + " ");
        }
        System.out.println();
        
        // DelayQueue - elements available after delay
        class DelayedTask implements Delayed {
            private final String name;
            private final long delayTime;
            
            DelayedTask(String name, long delayMs) {
                this.name = name;
                this.delayTime = System.currentTimeMillis() + delayMs;
            }
            
            @Override
            public long getDelay(TimeUnit unit) {
                long diff = delayTime - System.currentTimeMillis();
                return unit.convert(diff, TimeUnit.MILLISECONDS);
            }
            
            @Override
            public int compareTo(Delayed o) {
                return Long.compare(this.delayTime, ((DelayedTask) o).delayTime);
            }
            
            @Override
            public String toString() {
                return name;
            }
        }
        
        DelayQueue<DelayedTask> delayQueue = new DelayQueue<>();
        delayQueue.put(new DelayedTask("Task1", 300));
        delayQueue.put(new DelayedTask("Task2", 100));
        delayQueue.put(new DelayedTask("Task3", 200));
        
        System.out.println("Taking from delay queue:");
        while (!delayQueue.isEmpty()) {
            DelayedTask task = delayQueue.take();
            System.out.println("Processed: " + task);
        }
    }
}

// ===============================================
// 6. COMPARABLE VS COMPARATOR
// ===============================================

class ComparableVsComparator {
    
    // Natural ordering with Comparable
    static class Employee implements Comparable<Employee> {
        private final String name;
        private final int salary;
        private final int age;
        
        Employee(String name, int salary, int age) {
            this.name = name;
            this.salary = salary;
            this.age = age;
        }
        
        // Natural ordering: by salary
        @Override
        public int compareTo(Employee other) {
            return Integer.compare(this.salary, other.salary);
        }
        
        @Override
        public String toString() {
            return name + "(salary=" + salary + ", age=" + age + ")";
        }
        
        public String getName() { return name; }
        public int getSalary() { return salary; }
        public int getAge() { return age; }
    }
    
    public static void demonstrateComparison() {
        List<Employee> employees = Arrays.asList(
            new Employee("Alice", 75000, 30),
            new Employee("Bob", 85000, 35),
            new Employee("Charlie", 65000, 28),
            new Employee("Diana", 95000, 40),
            new Employee("Eve", 75000, 32)
        );
        
        // Natural ordering (Comparable)
        System.out.println("Original: " + employees);
        Collections.sort(employees);
        System.out.println("Sorted by salary (natural): " + employees);
        
        // Custom ordering with Comparator
        employees.sort(Comparator.comparing(Employee::getName));
        System.out.println("Sorted by name: " + employees);
        
        // Chained comparators
        employees.sort(
            Comparator.comparing(Employee::getSalary)
                     .thenComparing(Employee::getAge)
                     .reversed()
        );
        System.out.println("Sorted by salary desc, then age desc: " + employees);
        
        // Complex comparator
        Comparator<Employee> complexComparator = 
            Comparator.comparing(Employee::getSalary, Comparator.reverseOrder())
                     .thenComparing(Employee::getName, String.CASE_INSENSITIVE_ORDER);
        employees.sort(complexComparator);
        System.out.println("Complex sort: " + employees);
    }
}

// ===============================================
// 7. WEAK & IDENTITY HASHMAPS
// ===============================================

class SpecializedMaps {
    
    public static void demonstrateWeakHashMap() {
        Map<Object, String> weakMap = new WeakHashMap<>();
        
        Object key1 = new Object();
        Object key2 = new Object();
        
        weakMap.put(key1, "Value 1");
        weakMap.put(key2, "Value 2");
        
        System.out.println("Before GC: " + weakMap.size());
        
        key1 = null; // Remove strong reference
        System.gc(); // Suggest garbage collection
        
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        System.out.println("After GC: " + weakMap.size());
        System.out.println("WeakHashMap: " + weakMap);
    }
    
    public static void demonstrateIdentityHashMap() {
        Map<String, String> identityMap = new IdentityHashMap<>();
        
        String s1 = new String("key");
        String s2 = new String("key");
        String s3 = "key"; // Interned
        
        identityMap.put(s1, "Value 1");
        identityMap.put(s2, "Value 2");
        identityMap.put(s3, "Value 3");
        
        System.out.println("IdentityHashMap size: " + identityMap.size());
        System.out.println("s1 == s2: " + (s1 == s2));
        System.out.println("s1.equals(s2): " + s1.equals(s2));
    }
}

// ===============================================
// 8. COLLECTION PERFORMANCE COMPARISON
// ===============================================

class PerformanceBenchmark {
    
    public static void compareListPerformance() {
        int size = 100000;
        
        // ArrayList
        List<Integer> arrayList = new ArrayList<>();
        long start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            arrayList.add(i);
        }
        long arrayListAdd = System.nanoTime() - start;
        
        start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            arrayList.get(i);
        }
        long arrayListGet = System.nanoTime() - start;
        
        // LinkedList
        List<Integer> linkedList = new LinkedList<>();
        start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            linkedList.add(i);
        }
        long linkedListAdd = System.nanoTime() - start;
        
        start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            linkedList.get(i);
        }
        long linkedListGet = System.nanoTime() - start;
        
        System.out.println("=== List Performance (100k elements) ===");
        System.out.printf("ArrayList - Add: %d ns, Get: %d ns%n", 
            arrayListAdd, arrayListGet);
        System.out.printf("LinkedList - Add: %d ns, Get: %d ns%n", 
            linkedListAdd, linkedListGet);
        System.out.printf("Get Performance: ArrayList is %.2fx faster%n",
            linkedListGet / (double) arrayListGet);
    }
    
    public static void compareSetPerformance() {
        int size = 100000;
        
        // HashSet
        Set<Integer> hashSet = new HashSet<>();
        long start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            hashSet.add(i);
        }
        long hashSetAdd = System.nanoTime() - start;
        
        // TreeSet
        Set<Integer> treeSet = new TreeSet<>();
        start = System.nanoTime();
        for (int i = 0; i < size; i++) {
            treeSet.add(i);
        }
        long treeSetAdd = System.nanoTime() - start;
        
        System.out.println("=== Set Performance (100k elements) ===");
        System.out.printf("HashSet add: %d ns%n", hashSetAdd);
        System.out.printf("TreeSet add: %d ns%n", treeSetAdd);
        System.out.printf("HashSet is %.2fx faster%n",
            treeSetAdd / (double) hashSetAdd);
    }
}

// ===============================================
// MAIN DEMO
// ===============================================

public class CollectionsPractice {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== COLLECTIONS FRAMEWORK PRACTICE ===\n");
        
        // 1. Custom ArrayList
        System.out.println("1. CUSTOM ARRAYLIST:");
        MyArrayList<String> myList = new MyArrayList<>();
        myList.add("A");
        myList.add("B");
        myList.add("C");
        System.out.println("Size: " + myList.size());
        for (String s : myList) {
            System.out.print(s + " ");
        }
        System.out.println();
        
        // 2. LRU Cache
        System.out.println("\n2. LRU CACHE:");
        LRUCache.demo();
        
        // 3. HashMap internals
        System.out.println("\n3. HASHMAP PERFORMANCE:");
        HashMapInternals.demonstrateHashMapBehavior();
        
        // 4. NavigableMap
        System.out.println("\n4. NAVIGABLE MAP:");
        TreeMapExamples.demonstrateNavigableMap();
        
        System.out.println("\n5. CUSTOM COMPARATOR:");
        TreeMapExamples.customComparator();
        
        // 6. ConcurrentHashMap
        System.out.println("\n6. CONCURRENT HASHMAP:");
        ConcurrentCollectionsDemo.demonstrateConcurrentHashMap();
        
        // 7. Comparable vs Comparator
        System.out.println("\n7. COMPARABLE VS COMPARATOR:");
        ComparableVsComparator.demonstrateComparison();
        
        // 8. Performance comparison
        System.out.println("\n8. PERFORMANCE BENCHMARKS:");
        PerformanceBenchmark.compareListPerformance();
        PerformanceBenchmark.compareSetPerformance();
        
        System.out.println("\n=== Practice Complete ===");
    }
}
