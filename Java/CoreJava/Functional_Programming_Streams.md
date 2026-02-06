# FAANG-Level Java Interview Preparation - Part 1

## 1. LAMBDA EXPRESSIONS & FUNCTIONAL INTERFACES

### Q1: What is a Functional Interface? Why was it introduced in Java 8?

**Answer:**
A Functional Interface is an interface with exactly ONE abstract method (SAM - Single Abstract Method). It can have multiple default and static methods, but only one abstract method.

**Why introduced:**
- To enable lambda expressions and functional programming
- To support passing behavior as parameters (higher-order functions)
- To reduce boilerplate code
- To enable better parallelism with Stream API

**Example:**
```java
@FunctionalInterface
interface Calculator {
    int calculate(int a, int b);
    
    // Can have default methods
    default int square(int n) {
        return n * n;
    }
    
    // Can have static methods
    static int add(int a, int b) {
        return a + b;
    }
}

// Usage
Calculator addition = (a, b) -> a + b;
Calculator multiplication = (a, b) -> a * b;
```

**Follow-up Q:** What happens if you add another abstract method?
**A:** Compilation error - it's no longer a functional interface.

---

### Q2: Explain the difference between Predicate, Function, Consumer, and Supplier.

**Answer:**

| Interface | Method | Input | Output | Use Case |
|-----------|--------|-------|--------|----------|
| **Predicate\<T\>** | `boolean test(T t)` | T | boolean | Filtering/testing conditions |
| **Function<T,R>** | `R apply(T t)` | T | R | Transforming data |
| **Consumer\<T\>** | `void accept(T t)` | T | void | Processing data (side effects) |
| **Supplier\<T\>** | `T get()` | none | T | Generating/providing values |

**Deep Dive Example:**
```java
// Predicate - Testing
Predicate<Integer> isEven = n -> n % 2 == 0;
Predicate<String> isLongString = s -> s.length() > 10;
Predicate<Employee> isHighEarner = emp -> emp.getSalary() > 100000;

List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);
numbers.stream().filter(isEven).collect(Collectors.toList()); // [2, 4]

// Function - Transformation
Function<String, Integer> stringLength = String::length;
Function<Employee, String> getName = Employee::getName;
Function<Integer, Integer> square = n -> n * n;

List<String> names = Arrays.asList("Alice", "Bob", "Charlie");
names.stream().map(stringLength).collect(Collectors.toList()); // [5, 3, 7]

// Consumer - Side effects (printing, saving, logging)
Consumer<String> print = System.out::println;
Consumer<Employee> saveToDb = emp -> database.save(emp);
Consumer<String> logger = msg -> log.info(msg);

names.forEach(print); // Prints each name

// Supplier - Lazy generation
Supplier<Double> randomValue = Math::random;
Supplier<LocalDateTime> currentTime = LocalDateTime::now;
Supplier<List<String>> listSupplier = ArrayList::new;

Stream.generate(randomValue).limit(5).forEach(System.out::println);
```

**Advanced Follow-up Q:** How do you chain these functional interfaces?
**A:**
```java
// Predicate chaining
Predicate<Integer> isPositive = n -> n > 0;
Predicate<Integer> isEven = n -> n % 2 == 0;
Predicate<Integer> isPositiveAndEven = isPositive.and(isEven);
Predicate<Integer> isPositiveOrEven = isPositive.or(isEven);
Predicate<Integer> isOdd = isEven.negate();

// Function chaining
Function<String, String> trim = String::trim;
Function<String, String> uppercase = String::toUpperCase;
Function<String, String> trimAndUppercase = trim.andThen(uppercase);
Function<String, String> uppercaseThenTrim = uppercase.compose(trim);

String result = trimAndUppercase.apply("  hello  "); // "HELLO"
```

---

### Q3: What is method reference? What are the different types?

**Answer:**
Method reference is a shorthand notation of a lambda expression to call a method. It uses the `::` operator.

**Four Types:**

**1. Static Method Reference:** `ClassName::staticMethod`
```java
// Lambda: (args) -> ClassName.staticMethod(args)
Function<String, Integer> parser = Integer::parseInt;
int num = parser.apply("123"); // 123

BiFunction<Integer, Integer, Integer> max = Math::max;
int result = max.apply(10, 20); // 20
```

**2. Instance Method Reference (on specific object):** `object::instanceMethod`
```java
String str = "Hello";
Supplier<Integer> lengthSupplier = str::length;
int len = lengthSupplier.get(); // 5

List<String> names = Arrays.asList("Alice", "Bob");
names.forEach(System.out::println); // System.out is the object
```

**3. Instance Method Reference (on arbitrary object):** `ClassName::instanceMethod`
```java
// Lambda: (obj, args) -> obj.instanceMethod(args)
Function<String, String> uppercase = String::toUpperCase;
String result = uppercase.apply("hello"); // "HELLO"

List<String> names = Arrays.asList("Charlie", "Alice", "Bob");
names.sort(String::compareToIgnoreCase);
```

**4. Constructor Reference:** `ClassName::new`
```java
// Lambda: (args) -> new ClassName(args)
Supplier<List<String>> listSupplier = ArrayList::new;
List<String> list = listSupplier.get();

Function<String, Employee> employeeCreator = Employee::new;
Employee emp = employeeCreator.apply("John");

// Array constructor
IntFunction<int[]> arrayCreator = int[]::new;
int[] array = arrayCreator.apply(10); // Creates array of size 10
```

**Interview Trick Question:** When would you prefer lambda over method reference?
**A:** When you need additional logic beyond just calling the method:
```java
// Can't use method reference here
list.forEach(item -> {
    log.info("Processing: " + item);
    process(item);
});
```

---

## 2. STREAM API (CRITICAL - 90% of FAANG interviews)

### Q4: Explain the difference between intermediate and terminal operations in Streams.

**Answer:**

**Intermediate Operations:**
- Return a new Stream
- **Lazy** - not executed until terminal operation is called
- Can be chained
- Examples: `filter()`, `map()`, `flatMap()`, `sorted()`, `distinct()`, `limit()`, `skip()`

**Terminal Operations:**
- Return non-Stream result (or void)
- **Eager** - triggers execution of the entire pipeline
- Can only be called once per stream
- Examples: `collect()`, `forEach()`, `reduce()`, `count()`, `anyMatch()`, `findFirst()`

**Deep Dive with Execution Flow:**
```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

// Nothing happens yet - intermediate operations are lazy
Stream<Integer> stream = numbers.stream()
    .filter(n -> {
        System.out.println("Filtering: " + n);
        return n % 2 == 0;
    })
    .map(n -> {
        System.out.println("Mapping: " + n);
        return n * n;
    });

// NOW execution starts - terminal operation
List<Integer> result = stream.collect(Collectors.toList());

/* Output shows lazy evaluation:
Filtering: 1
Filtering: 2
Mapping: 2
Filtering: 3
Filtering: 4
Mapping: 4
... (processes one element at a time through entire pipeline)
*/
```

**Key Insight for FAANG:** Stream operations use **vertical processing** (one element through entire pipeline) not horizontal (all elements through filter, then all through map).

**Advanced Question:** What happens if you try to reuse a stream?
```java
Stream<Integer> stream = numbers.stream();
long count = stream.count(); // Terminal operation
List<Integer> list = stream.collect(Collectors.toList()); // IllegalStateException!
```

---

### Q5: Explain flatMap() with a complex real-world example.

**Answer:**
`flatMap()` is used to flatten nested structures. It transforms each element into a Stream and then flattens all those streams into a single stream.

**Signature:** `<R> Stream<R> flatMap(Function<T, Stream<R>> mapper)`

**Real-World Scenarios:**

**Scenario 1: Flattening List of Lists**
```java
// You have departments, each with multiple employees
class Department {
    String name;
    List<Employee> employees;
}

List<Department> departments = Arrays.asList(
    new Department("IT", Arrays.asList(emp1, emp2, emp3)),
    new Department("HR", Arrays.asList(emp4, emp5)),
    new Department("Sales", Arrays.asList(emp6, emp7, emp8))
);

// Get all employees across all departments
List<Employee> allEmployees = departments.stream()
    .flatMap(dept -> dept.employees.stream())
    .collect(Collectors.toList());

// Get all employee names
List<String> allNames = departments.stream()
    .flatMap(dept -> dept.employees.stream())
    .map(Employee::getName)
    .collect(Collectors.toList());
```

**Scenario 2: Processing Orders with Line Items**
```java
class Order {
    List<LineItem> items;
}

class LineItem {
    String productId;
    int quantity;
    double price;
}

List<Order> orders = getOrders();

// Get all unique product IDs from all orders
Set<String> allProductIds = orders.stream()
    .flatMap(order -> order.items.stream())
    .map(LineItem::getProductId)
    .collect(Collectors.toSet());

// Calculate total revenue
double totalRevenue = orders.stream()
    .flatMap(order -> order.items.stream())
    .mapToDouble(item -> item.quantity * item.price)
    .sum();
```

**Scenario 3: String Processing**
```java
List<String> sentences = Arrays.asList(
    "Hello World",
    "Java Streams",
    "Functional Programming"
);

// Get all unique words
List<String> allWords = sentences.stream()
    .flatMap(sentence -> Arrays.stream(sentence.split(" ")))
    .distinct()
    .collect(Collectors.toList());
// Result: [Hello, World, Java, Streams, Functional, Programming]

// Get all characters
List<Character> allChars = sentences.stream()
    .flatMap(sentence -> sentence.chars().mapToObj(c -> (char) c))
    .collect(Collectors.toList());
```

**Scenario 4: File Processing (FAANG favorite)**
```java
// Read multiple files and process all lines
List<Path> files = Arrays.asList(
    Paths.get("file1.txt"),
    Paths.get("file2.txt")
);

List<String> allLines = files.stream()
    .flatMap(path -> {
        try {
            return Files.lines(path);
        } catch (IOException e) {
            return Stream.empty();
        }
    })
    .filter(line -> !line.isEmpty())
    .collect(Collectors.toList());
```

**map() vs flatMap() - Critical Difference:**
```java
List<List<Integer>> numbers = Arrays.asList(
    Arrays.asList(1, 2, 3),
    Arrays.asList(4, 5, 6),
    Arrays.asList(7, 8, 9)
);

// Using map - returns Stream<Stream<Integer>>
Stream<Stream<Integer>> mapResult = numbers.stream()
    .map(list -> list.stream()); // Wrong!

// Using flatMap - returns Stream<Integer>
Stream<Integer> flatMapResult = numbers.stream()
    .flatMap(list -> list.stream()); // Correct!

List<Integer> flattened = flatMapResult.collect(Collectors.toList());
// Result: [1, 2, 3, 4, 5, 6, 7, 8, 9]
```

---

### Q6: How does Collectors.groupingBy() work? Provide advanced examples.

**Answer:**
`groupingBy()` is a collector that groups elements based on a classifier function, returning a `Map<K, List<V>>`.

**Basic Syntax:**
```java
Collectors.groupingBy(
    Function<T, K> classifier,           // How to group
    Supplier<Map> mapFactory,             // Map type (optional)
    Collector<T, A, D> downstream         // How to process each group (optional)
)
```

**Level 1: Basic Grouping**
```java
class Employee {
    String name;
    String department;
    int age;
    double salary;
}

List<Employee> employees = getEmployees();

// Group by department
Map<String, List<Employee>> byDept = employees.stream()
    .collect(Collectors.groupingBy(Employee::getDepartment));

// Result: {IT=[emp1, emp2], HR=[emp3, emp4], Sales=[emp5]}
```

**Level 2: Grouping with Downstream Collectors**
```java
// Count employees per department
Map<String, Long> countByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.counting()
    ));
// Result: {IT=2, HR=2, Sales=1}

// Average salary per department
Map<String, Double> avgSalaryByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.averagingDouble(Employee::getSalary)
    ));
// Result: {IT=75000.0, HR=65000.0, Sales=80000.0}

// Sum of salaries per department
Map<String, Double> totalSalaryByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.summingDouble(Employee::getSalary)
    ));

// Get employee names per department
Map<String, List<String>> namesByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.mapping(
            Employee::getName,
            Collectors.toList()
        )
    ));
// Result: {IT=[John, Sarah], HR=[Mike, Lisa]}
```

**Level 3: Multi-Level Grouping**
```java
// Group by department, then by age range
Map<String, Map<String, List<Employee>>> multiLevel = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.groupingBy(emp -> 
            emp.getAge() < 30 ? "Young" : "Senior"
        )
    ));
// Result: {IT={Young=[emp1], Senior=[emp2]}, HR={Young=[emp3, emp4]}}

// Group by department and get salary statistics
Map<String, DoubleSummaryStatistics> salaryStats = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.summarizingDouble(Employee::getSalary)
    ));

// Access statistics
DoubleSummaryStatistics itStats = salaryStats.get("IT");
double avgItSalary = itStats.getAverage();
double maxItSalary = itStats.getMax();
long itCount = itStats.getCount();
```

**Level 4: Advanced - Custom Map Type**
```java
// Use TreeMap for sorted keys
Map<String, List<Employee>> sortedByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        TreeMap::new,  // Sorted map
        Collectors.toList()
    ));

// Use LinkedHashMap to preserve insertion order
Map<String, List<Employee>> orderedByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        LinkedHashMap::new,
        Collectors.toList()
    ));
```

**Level 5: Complex Real-World Example**
```java
// Group by department, get highest paid employee per department
Map<String, Optional<Employee>> highestPaidByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.maxBy(Comparator.comparing(Employee::getSalary))
    ));

// Group by department, get top 3 earners per department
Map<String, List<Employee>> top3ByDept = employees.stream()
    .collect(Collectors.groupingBy(
        Employee::getDepartment,
        Collectors.collectingAndThen(
            Collectors.toList(),
            list -> list.stream()
                .sorted(Comparator.comparing(Employee::getSalary).reversed())
                .limit(3)
                .collect(Collectors.toList())
        )
    ));

// Partition by salary threshold and count
Map<Boolean, Long> highLowEarners = employees.stream()
    .collect(Collectors.partitioningBy(
        emp -> emp.getSalary() > 70000,
        Collectors.counting()
    ));
// Result: {false=3, true=5} (3 below threshold, 5 above)
```

**FAANG Interview Question:** What's the difference between `groupingBy()` and `partitioningBy()`?

**Answer:**
- `partitioningBy()`: Binary classification (true/false), returns `Map<Boolean, List<T>>`
- `groupingBy()`: Multi-way classification, returns `Map<K, List<T>>`
- `partitioningBy()` is more efficient when you have binary classification

```java
// partitioningBy - only 2 groups
Map<Boolean, List<Employee>> partition = employees.stream()
    .collect(Collectors.partitioningBy(emp -> emp.getAge() >= 30));
// Result: {false=[youngEmps], true=[seniorEmps]}

// groupingBy - multiple groups
Map<Integer, List<Employee>> groups = employees.stream()
    .collect(Collectors.groupingBy(emp -> emp.getAge() / 10));
// Result: {2=[20s], 3=[30s], 4=[40s], 5=[50s]}
```

---

### Q7: Explain the reduce() operation with examples. What's the difference between reduce() variations?

**Answer:**
`reduce()` performs a reduction on the elements of a stream using an associative accumulation function, and returns an `Optional` or a single value.

**Three Forms of reduce():**

**Form 1: `Optional<T> reduce(BinaryOperator<T> accumulator)`**
```java
List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);

// Sum of all numbers
Optional<Integer> sum = numbers.stream()
    .reduce((a, b) -> a + b);
// or
Optional<Integer> sum2 = numbers.stream()
    .reduce(Integer::sum);

System.out.println(sum.get()); // 15

// Max value
Optional<Integer> max = numbers.stream()
    .reduce((a, b) -> a > b ? a : b);
// or
Optional<Integer> max2 = numbers.stream()
    .reduce(Integer::max);

// Why Optional? Because stream might be empty!
List<Integer> empty = Arrays.asList();
Optional<Integer> result = empty.stream().reduce(Integer::sum);
System.out.println(result.isPresent()); // false
```

**Form 2: `T reduce(T identity, BinaryOperator<T> accumulator)`**
```java
// identity is the starting value
int sum = numbers.stream()
    .reduce(0, (a, b) -> a + b);
System.out.println(sum); // 15

int product = numbers.stream()
    .reduce(1, (a, b) -> a * b);
System.out.println(product); // 120

// String concatenation
List<String> words = Arrays.asList("Hello", "World", "Java");
String sentence = words.stream()
    .reduce("", (a, b) -> a + " " + b);
System.out.println(sentence.trim()); // "Hello World Java"

// With empty stream - returns identity
int emptySum = Arrays.<Integer>asList().stream()
    .reduce(0, Integer::sum);
System.out.println(emptySum); // 0 (identity value)
```

**Form 3: `<U> U reduce(U identity, BiFunction<U,T,U> accumulator, BinaryOperator<U> combiner)`**

This form is for parallel processing where types may differ.

```java
// Scenario: Sum of lengths of all strings
List<String> words = Arrays.asList("Hello", "World", "Java", "Streams");

int totalLength = words.stream()
    .reduce(
        0,                              // identity
        (sum, word) -> sum + word.length(),  // accumulator
        (sum1, sum2) -> sum1 + sum2     // combiner (for parallel)
    );
System.out.println(totalLength); // 21

// Parallel version - combiner is used!
int parallelTotal = words.parallelStream()
    .reduce(
        0,
        (sum, word) -> sum + word.length(),
        Integer::sum  // Combines partial results from different threads
    );
```

**Real-World Complex Examples:**

```java
class Transaction {
    String type;  // DEBIT or CREDIT
    double amount;
    
    Transaction(String type, double amount) {
        this.type = type;
        this.amount = amount;
    }
}

List<Transaction> transactions = Arrays.asList(
    new Transaction("CREDIT", 100),
    new Transaction("DEBIT", 50),
    new Transaction("CREDIT", 200),
    new Transaction("DEBIT", 30)
);

// Calculate net balance
double balance = transactions.stream()
    .reduce(
        0.0,
        (bal, txn) -> txn.type.equals("CREDIT") 
            ? bal + txn.amount 
            : bal - txn.amount,
        Double::sum
    );
System.out.println(balance); // 220.0

// Custom object accumulation
class Summary {
    int count;
    double total;
    
    Summary(int count, double total) {
        this.count = count;
        this.total = total;
    }
    
    Summary add(Transaction txn) {
        return new Summary(count + 1, total + txn.amount);
    }
    
    Summary combine(Summary other) {
        return new Summary(count + other.count, total + other.total);
    }
}

Summary summary = transactions.stream()
    .reduce(
        new Summary(0, 0),
        Summary::add,
        Summary::combine
    );
```

**FAANG Follow-up:** Why is the combiner important for parallel streams?

**Answer:**
In parallel streams, the stream is split into chunks, each processed independently:
```java
[1, 2, 3, 4, 5, 6, 7, 8] (parallel)
   /              \
[1,2,3,4]      [5,6,7,8]
   /  \           /  \
[1,2] [3,4]   [5,6] [7,8]

// Each chunk is reduced using accumulator
3     7        11    15

// Results are combined using combiner
  10           26
       \      /
         36
```

**Critical Interview Point:** The combiner must be **associative** and **compatible** with the identity:
```java
// Associative: (a op b) op c == a op (b op c)
// Compatible: combiner.apply(identity, i) == i
```

---

## 3. OPTIONAL CLASS

### Q8: Why was Optional introduced? What problems does it solve?

**Answer:**

**Problems with null:**
1. NullPointerException - #1 cause of runtime errors
2. Requires defensive null checks everywhere
3. Breaks method contracts (return type doesn't indicate possibility of null)
4. Makes code verbose and error-prone

**Optional Benefits:**
- **Explicit API contract** - declares that a value might be absent
- **Forces handling** of absent values
- **Functional approach** to null handling
- **Better code readability**

**Bad Old Way:**
```java
public User getUserById(Long id) {
    User user = database.find(id);
    return user; // Could be null!
}

// Client code - easy to forget null check
User user = getUserById(1L);
String email = user.getEmail(); // NPE if user is null!

// Defensive programming
User user = getUserById(1L);
if (user != null) {
    String email = user.getEmail();
    if (email != null) {
        String domain = email.substring(email.indexOf('@'));
        // Nested hell...
    }
}
```

**Good Optional Way:**
```java
public Optional<User> getUserById(Long id) {
    User user = database.find(id);
    return Optional.ofNullable(user);
}

// Client knows value might be absent
Optional<User> userOpt = getUserById(1L);
String email = userOpt
    .map(User::getEmail)
    .orElse("no-email@example.com");

// Chaining operations safely
String domain = getUserById(1L)
    .map(User::getEmail)
    .filter(email -> email.contains("@"))
    .map(email -> email.substring(email.indexOf('@') + 1))
    .orElse("unknown");
```

---

### Q9: What are the best practices and anti-patterns with Optional?

**BEST PRACTICES:**

**1. Never return null from a method returning Optional**
```java
// BAD
public Optional<User> findUser(Long id) {
    return null; // Defeats the purpose!
}

// GOOD
public Optional<User> findUser(Long id) {
    return Optional.empty(); // or Optional.ofNullable(user)
}
```

**2. Don't use Optional.get() without checking isPresent()**
```java
// BAD - defeats the purpose, same as null
Optional<User> user = findUser(1L);
if (user.isPresent()) {
    System.out.println(user.get());
}

// GOOD - use functional methods
findUser(1L).ifPresent(u -> System.out.println(u));
// or
String name = findUser(1L)
    .map(User::getName)
    .orElse("Unknown");
```

**3. Use orElse vs orElseGet correctly**
```java
// orElse - value is ALWAYS evaluated (even if Optional has value)
String name = findUser(1L)
    .map(User::getName)
    .orElse(getDefaultName()); // getDefaultName() ALWAYS called!

// orElseGet - Supplier only evaluated if Optional is empty
String name = findUser(1L)
    .map(User::getName)
    .orElseGet(() -> getDefaultName()); // Only called if needed

// Performance critical code
expensive = optional.orElseGet(() -> expensiveComputation()); // GOOD
expensive = optional.orElse(expensiveComputation()); // BAD
```

**4. Use orElseThrow for mandatory values**
```java
User user = findUser(1L)
    .orElseThrow(() -> new UserNotFoundException("User not found: " + 1L));

// Java 10+: orElseThrow() without arguments
User user = findUser(1L)
    .orElseThrow(); // Throws NoSuchElementException
```

**ANTI-PATTERNS:**

**1. Never use Optional for fields**
```java
// BAD - Optional is not Serializable, adds overhead
class User {
    private Optional<String> middleName; // NO!
}

// GOOD - use null for optional fields
class User {
    private String middleName; // Can be null
    
    public Optional<String> getMiddleName() {
        return Optional.ofNullable(middleName);
    }
}
```

**2. Don't use Optional for collections**
```java
// BAD
public Optional<List<User>> getUsers() {
    return Optional.ofNullable(users);
}

// GOOD - return empty collection
public List<User> getUsers() {
    return users != null ? users : Collections.emptyList();
}
```

**3. Don't use Optional as method parameters**
```java
// BAD - caller has to wrap value
public void process(Optional<String> data) {
    data.ifPresent(d -> System.out.println(d));
}
// Caller: process(Optional.of("value"));

// GOOD - use overloading or null
public void process(String data) {
    if (data != null) {
        System.out.println(data);
    }
}
```

**4. Don't nest Optionals**
```java
// BAD
Optional<Optional<User>> nested = Optional.of(Optional.of(user));

// GOOD - use flatMap
Optional<String> email = findUser(1L)
    .flatMap(user -> user.getEmail()); // If getEmail() returns Optional

// Example:
class User {
    private String name;
    
    public Optional<String> getEmail() {
        // Email might not be set
        return Optional.ofNullable(email);
    }
}

// Wrong way
Optional<Optional<String>> wrong = findUser(1L)
    .map(User::getEmail); // Returns Optional<Optional<String>>

// Right way
Optional<String> right = findUser(1L)
    .flatMap(User::getEmail); // Returns Optional<String>
```

---

### Q10: Provide complex real-world Optional examples used in production.

**Scenario 1: Configuration Management**
```java
class AppConfig {
    private Map<String, String> properties = new HashMap<>();
    
    // Get configuration with fallback chain
    public String getProperty(String key) {
        return Optional.ofNullable(properties.get(key))
            .or(() -> getFromEnvironment(key))
            .or(() -> getFromSystemProperties(key))
            .orElse(getDefaultValue(key));
    }
    
    private Optional<String> getFromEnvironment(String key) {
        return Optional.ofNullable(System.getenv(key));
    }
    
    private Optional<String> getFromSystemProperties(String key) {
        return Optional.ofNullable(System.getProperty(key));
    }
    
    private String getDefaultValue(String key) {
        return "default-" + key;
    }
}
```

**Scenario 2: User Profile Processing**
```java
class UserService {
    public String getUserDisplayName(Long userId) {
        return findUser(userId)
            .flatMap(User::getFullName)      // Optional<String>
            .or(() -> findUser(userId)
                .flatMap(User::getUsername))  // Fallback to username
            .map(String::toUpperCase)
            .orElse("ANONYMOUS");
    }
    
    public boolean isAdultUser(Long userId) {
        return findUser(userId)
            .flatMap(User::getAge)
            .filter(age -> age >= 18)
            .isPresent();
    }
    
    public void sendEmailIfAvailable(Long userId, String message) {
        findUser(userId)
            .flatMap(User::getEmail)
            .filter(this::isValidEmail)
            .ifPresent(email -> emailService.send(email, message));
    }
}
```

**Scenario 3: E-commerce Price Calculation**
```java
class PriceCalculator {
    public double calculateFinalPrice(Long productId, Long userId) {
        Optional<Product> product = productRepo.findById(productId);
        Optional<User> user = userRepo.findById(userId);
        
        return product.map(Product::getBasePrice)
            .map(basePrice -> applyDiscount(basePrice, user))
            .map(discountedPrice -> applyTax(discountedPrice, user))
            .orElse(0.0);
    }
    
    private double applyDiscount(double price, Optional<User> user) {
        double discount = user
            .flatMap(User::getMembershipLevel)
            .map(this::getDiscountForLevel)
            .orElse(0.0);
        return price * (1 - discount);
    }
    
    private double applyTax(double price, Optional<User> user) {
        double taxRate = user
            .flatMap(User::getAddress)
            .map(Address::getState)
            .map(this::getTaxRateForState)
            .orElse(0.0);
        return price * (1 + taxRate);
    }
}
```

**Scenario 4: Data Pipeline with Optional**
```java
class DataPipeline {
    public Optional<ProcessedData> processData(Long id) {
        return fetchRawData(id)
            .filter(this::isValid)
            .map(this::transform)
            .map(this::enrich)
            .filter(this::meetsQualityCriteria)
            .map(this::finalize);
    }
    
    private Optional<RawData> fetchRawData(Long id) {
        // Database call
        return Optional.ofNullable(database.find(id));
    }
    
    private boolean isValid(RawData data) {
        return data.getStatus().equals("VALID");
    }
    
    private TransformedData transform(RawData data) {
        return transformer.apply(data);
    }
    
    private EnrichedData enrich(TransformedData data) {
        return enricher.enrich(data);
    }
    
    private boolean meetsQualityCriteria(EnrichedData data) {
        return data.getScore() > 0.8;
    }
    
    private ProcessedData finalize(EnrichedData data) {
        return new ProcessedData(data);
    }
}

// Usage
dataService.processData(123L)
    .ifPresentOrElse(
        data -> logger.info("Processed: " + data),
        () -> logger.warn("No data to process")
    );
```

---

## 4. DATE AND TIME API

### Q11: Why was the new Date-Time API introduced in Java 8? What problems did it solve?

**Answer:**

**Problems with old java.util.Date and Calendar:**

1. **Mutability** - Not thread-safe
```java
// OLD - Mutable, not thread-safe
Date date = new Date();
date.setTime(123456789L); // Can be modified!

// NEW - Immutable, thread-safe
LocalDate date = LocalDate.now();
LocalDate newDate = date.plusDays(1); // Returns new instance
```

2. **Poor API Design**
```java
// OLD - Month is 0-indexed (confusing!)
Date date = new Date(2024, 0, 15); // January 15, 2024? No! Year 3924!
Calendar cal = Calendar.getInstance();
cal.set(2024, 0, 15); // January (0 = January, confusing!)

// NEW - Intuitive
LocalDate date = LocalDate.of(2024, Month.JANUARY, 15);
// or
LocalDate date = LocalDate.of(2024, 1, 15); // 1 = January
```

3. **No timezone support in Date**
```java
// OLD - Date doesn't truly handle timezones
Date date = new Date(); // Actually stores milliseconds since epoch (UTC)

// NEW - Explicit timezone support
ZonedDateTime nyTime = ZonedDateTime.now(ZoneId.of("America/New_York"));
ZonedDateTime tokyoTime = nyTime.withZoneSameInstant(ZoneId.of("Asia/Tokyo"));
```

4. **Difficult date arithmetic**
```java
// OLD - Complex and error-prone
Calendar cal = Calendar.getInstance();
cal.add(Calendar.DAY_OF_MONTH, 5);
cal.add(Calendar.MONTH, -2);

// NEW - Fluent and clear
LocalDate date = LocalDate.now()
    .plusDays(5)
    .minusMonths(2);
```

---

### Q12: Explain the different date-time classes and when to use each.

**Answer:**

**Core Classes:**

| Class | Use Case | Example |
|-------|----------|---------|
| **LocalDate** | Date without time/timezone | Birthdate, Due date |
| **LocalTime** | Time without date/timezone | Meeting time, Store hours |
| **LocalDateTime** | Date + Time, no timezone | Event timestamp (local) |
| **ZonedDateTime** | Date + Time + Timezone | International events |
| **Instant** | Timestamp (machine time) | Logging, DB timestamps |
| **Period** | Date-based duration | Age, Subscription period |
| **Duration** | Time-based duration | Execution time, Timeout |

**Detailed Examples:**

**LocalDate - Date without time**
```java
// Current date
LocalDate today = LocalDate.now();

// Specific date
LocalDate birthday = LocalDate.of(1990, Month.JANUARY, 15);
LocalDate parsed = LocalDate.parse("2024-01-15");

// Manipulations
LocalDate tomorrow = today.plusDays(1);
LocalDate nextMonth = today.plusMonths(1);
LocalDate lastYear = today.minusYears(1);

// Queries
int year = today.getYear();
Month month = today.getMonth();
int dayOfMonth = today.getDayOfMonth();
DayOfWeek dayOfWeek = today.getDayOfWeek();

// Comparisons
boolean isBefore = birthday.isBefore(today);
boolean isAfter = birthday.isAfter(today);
boolean isEqual = birthday.equals(today);

// First/last day of month
LocalDate firstDay = today.withDayOfMonth(1);
LocalDate lastDay = today.with(TemporalAdjusters.lastDayOfMonth());

// Next Monday
LocalDate nextMonday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
```

**LocalTime - Time without date**
```java
LocalTime now = LocalTime.now();
LocalTime meeting = LocalTime.of(14, 30); // 2:30 PM
LocalTime precise = LocalTime.of(14, 30, 45, 123456789); // With nanos

// Manipulations
LocalTime later = now.plusHours(2);
LocalTime earlier = now.minusMinutes(30);

// Formatting
String formatted = meeting.format(DateTimeFormatter.ofPattern("hh:mm a"));
// Result: "02:30 PM"
```

**LocalDateTime - Date + Time (no timezone)**
```java
LocalDateTime now = LocalDateTime.now();
LocalDateTime specific = LocalDateTime.of(2024, 1, 15, 14, 30);
LocalDateTime combined = LocalDateTime.of(
    LocalDate.of(2024, 1, 15),
    LocalTime.of(14, 30)
);

// Manipulations
LocalDateTime future = now.plusDays(5).plusHours(2);

// Extract components
LocalDate date = now.toLocalDate();
LocalTime time = now.toLocalTime();
```

**ZonedDateTime - With timezone (IMPORTANT for global apps)**
```java
// Current time in specific timezone
ZonedDateTime nyTime = ZonedDateTime.now(ZoneId.of("America/New_York"));
ZonedDateTime tokyoTime = ZonedDateTime.now(ZoneId.of("Asia/Tokyo"));

// Convert between timezones
ZonedDateTime nyToTokyo = nyTime.withZoneSameInstant(ZoneId.of("Asia/Tokyo"));

// Create specific zoned datetime
ZonedDateTime meeting = ZonedDateTime.of(
    LocalDateTime.of(2024, 1, 15, 14, 30),
    ZoneId.of("America/New_York")
);

// Handle DST (Daylight Saving Time) automatically
ZonedDateTime beforeDST = ZonedDateTime.of(
    LocalDateTime.of(2024, 3, 10, 1, 30),
    ZoneId.of("America/New_York")
);
ZonedDateTime afterDST = beforeDST.plusHours(2); // Handles DST change
```

**Instant - Machine timestamp (always UTC)**
```java
// Current timestamp
Instant now = Instant.now();

// From epoch seconds
Instant instant = Instant.ofEpochSecond(1609459200L);

// Convert to/from ZonedDateTime
Instant instant = ZonedDateTime.now().toInstant();
ZonedDateTime zdt = instant.atZone(ZoneId.of("America/New_York"));

// Database timestamps
Timestamp sqlTimestamp = Timestamp.from(instant);
Instant fromSql = sqlTimestamp.toInstant();

// Duration between instants
Instant start = Instant.now();
// ... do work ...
Instant end = Instant.now();
Duration duration = Duration.between(start, end);
System.out.println("Took: " + duration.toMillis() + "ms");
```

**Period - Date-based duration**
```java
LocalDate birth = LocalDate.of(1990, 1, 15);
LocalDate today = LocalDate.now();

// Calculate age
Period age = Period.between(birth, today);
System.out.println(age.getYears() + " years, " + 
                   age.getMonths() + " months, " + 
                   age.getDays() + " days");

// Create period
Period twoMonths = Period.ofMonths(2);
Period oneYear = Period.ofYears(1);
Period complex = Period.of(1, 6, 15); // 1 year, 6 months, 15 days

// Add period to date
LocalDate future = today.plus(twoMonths);
```

**Duration - Time-based duration**
```java
LocalTime start = LocalTime.of(9, 0);
LocalTime end = LocalTime.of(17, 30);

Duration workDay = Duration.between(start, end);
System.out.println(workDay.toHours() + " hours"); // 8 hours
System.out.println(workDay.toMinutes() + " minutes"); // 510 minutes

// Create duration
Duration fiveMinutes = Duration.ofMinutes(5);
Duration twoHours = Duration.ofHours(2);
Duration precise = Duration.ofSeconds(90); // 1.5 minutes

// Use with Instant
Instant start = Instant.now();
Instant end = start.plus(Duration.ofHours(2));
```

---

### Q13: Provide complex real-world Date-Time scenarios (FAANG favorite)

**Scenario 1: Meeting Scheduler Across Timezones**
```java
class MeetingScheduler {
    
    // Schedule meeting for 2 PM New York time, show in all participant timezones
    public Map<String, ZonedDateTime> scheduleMeeting(
            LocalDateTime localTime,
            String hostTimezone,
            List<String> participantTimezones) {
        
        ZonedDateTime hostTime = ZonedDateTime.of(
            localTime,
            ZoneId.of(hostTimezone)
        );
        
        Map<String, ZonedDateTime> meetingTimes = new HashMap<>();
        meetingTimes.put(hostTimezone, hostTime);
        
        for (String tz : participantTimezones) {
            ZonedDateTime participantTime = hostTime.withZoneSameInstant(
                ZoneId.of(tz)
            );
            meetingTimes.put(tz, participantTime);
        }
        
        return meetingTimes;
    }
    
    // Find best meeting time considering business hours in all timezones
    public Optional<ZonedDateTime> findBestMeetingTime(
            List<String> timezones,
            LocalDate date) {
        
        // Business hours: 9 AM - 5 PM
        LocalTime businessStart = LocalTime.of(9, 0);
        LocalTime businessEnd = LocalTime.of(17, 0);
        
        // Try each hour of the day
        for (int hour = 0; hour < 24; hour++) {
            LocalDateTime candidate = LocalDateTime.of(date, LocalTime.of(hour, 0));
            
            boolean worksForAll = timezones.stream().allMatch(tz -> {
                ZonedDateTime timeInZone = ZonedDateTime.of(
                    candidate,
                    ZoneId.of(timezones.get(0))
                ).withZoneSameInstant(ZoneId.of(tz));
                
                LocalTime localTime = timeInZone.toLocalTime();
                return !localTime.isBefore(businessStart) && 
                       !localTime.isAfter(businessEnd);
            });
            
            if (worksForAll) {
                return Optional.of(ZonedDateTime.of(
                    candidate,
                    ZoneId.of(timezones.get(0))
                ));
            }
        }
        
        return Optional.empty();
    }
}
```

**Scenario 2: Subscription Management**
```java
class SubscriptionService {
    
    static class Subscription {
        LocalDate startDate;
        Period period; // Monthly, yearly, etc.
        
        public LocalDate getNextBillingDate() {
            LocalDate today = LocalDate.now();
            LocalDate nextBilling = startDate;
            
            while (nextBilling.isBefore(today) || nextBilling.equals(today)) {
                nextBilling = nextBilling.plus(period);
            }
            
            return nextBilling;
        }
        
        public long daysUntilRenewal() {
            return ChronoUnit.DAYS.between(LocalDate.now(), getNextBillingDate());
        }
        
        public boolean isExpired() {
            return getNextBillingDate().isBefore(LocalDate.now());
        }
        
        public List<LocalDate> getBillingHistory(int months) {
            List<LocalDate> history = new ArrayList<>();
            LocalDate current = startDate;
            LocalDate end = LocalDate.now();
            
            while (current.isBefore(end) && history.size() < months) {
                history.add(current);
                current = current.plus(period);
            }
            
            return history;
        }
    }
    
    // Calculate prorated refund
    public double calculateProratedRefund(
            Subscription subscription,
            double totalAmount,
            LocalDate cancellationDate) {
        
        LocalDate billingStart = subscription.startDate;
        LocalDate billingEnd = subscription.getNextBillingDate();
        
        long totalDays = ChronoUnit.DAYS.between(billingStart, billingEnd);
        long daysRemaining = ChronoUnit.DAYS.between(cancellationDate, billingEnd);
        
        return (totalAmount / totalDays) * daysRemaining;
    }
}
```

**Scenario 3: Time-based Analytics**
```java
class AnalyticsService {
    
    static class Event {
        Instant timestamp;
        String type;
        double value;
    }
    
    // Group events by hour for last 24 hours
    public Map<LocalDateTime, List<Event>> groupEventsByHour(
            List<Event> events,
            ZoneId timezone) {
        
        LocalDateTime now = LocalDateTime.now(timezone);
        LocalDateTime dayAgo = now.minusDays(1);
        
        return events.stream()
            .filter(e -> {
                LocalDateTime eventTime = LocalDateTime.ofInstant(
                    e.timestamp,
                    timezone
                );
                return eventTime.isAfter(dayAgo);
            })
            .collect(Collectors.groupingBy(e -> {
                LocalDateTime eventTime = LocalDateTime.ofInstant(
                    e.timestamp,
                    timezone
                );
                return eventTime.truncatedTo(ChronoUnit.HOURS);
            }));
    }
    
    // Calculate average response time over period
    public Duration getAverageResponseTime(
            List<Event> requests,
            List<Event> responses) {
        
        Map<String, Instant> requestMap = requests.stream()
            .collect(Collectors.toMap(e -> e.type, e -> e.timestamp));
        
        List<Duration> durations = responses.stream()
            .filter(r -> requestMap.containsKey(r.type))
            .map(r -> Duration.between(requestMap.get(r.type), r.timestamp))
            .collect(Collectors.toList());
        
        long avgMillis = durations.stream()
            .mapToLong(Duration::toMillis)
            .sum() / durations.size();
        
        return Duration.ofMillis(avgMillis);
    }
    
    // Find peak usage hours
    public List<LocalTime> findPeakHours(
            List<Event> events,
            ZoneId timezone,
            int topN) {
        
        Map<LocalTime, Long> hourCounts = events.stream()
            .collect(Collectors.groupingBy(
                e -> LocalDateTime.ofInstant(e.timestamp, timezone)
                    .toLocalTime()
                    .truncatedTo(ChronoUnit.HOURS),
                Collectors.counting()
            ));
        
        return hourCounts.entrySet().stream()
            .sorted(Map.Entry.<LocalTime, Long>comparingByValue().reversed())
            .limit(topN)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }
}
```

**Scenario 4: Working Days Calculator**
```java
class BusinessDayCalculator {
    
    private Set<LocalDate> holidays;
    
    public BusinessDayCalculator(Set<LocalDate> holidays) {
        this.holidays = holidays;
    }
    
    public boolean isBusinessDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && 
               day != DayOfWeek.SUNDAY && 
               !holidays.contains(date);
    }
    
    public LocalDate addBusinessDays(LocalDate start, int days) {
        LocalDate result = start;
        int addedDays = 0;
        
        while (addedDays < days) {
            result = result.plusDays(1);
            if (isBusinessDay(result)) {
                addedDays++;
            }
        }
        
        return result;
    }
    
    public long countBusinessDays(LocalDate start, LocalDate end) {
        return Stream.iterate(start, date -> date.plusDays(1))
            .limit(ChronoUnit.DAYS.between(start, end) + 1)
            .filter(this::isBusinessDay)
            .count();
    }
    
    // Calculate SLA deadline (e.g., 3 business days from now)
    public ZonedDateTime calculateSLADeadline(
            ZonedDateTime start,
            int businessDays,
            LocalTime endOfDay) {
        
        LocalDate deadline = addBusinessDays(start.toLocalDate(), businessDays);
        return ZonedDateTime.of(deadline, endOfDay, start.getZone());
    }
}
```

**Continue to next part for Memory Management, Concurrency, etc.**