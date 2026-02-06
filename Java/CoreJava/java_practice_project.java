// ===============================================
// COMPREHENSIVE JAVA 8-21 PRACTICE PROJECT
// Real-time Order Processing & Analytics System
// ===============================================

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.*;
import static java.util.stream.Collectors.*;

// ===============================================
// JAVA 17+ FEATURES: SEALED CLASSES & RECORDS
// ===============================================

// Sealed class hierarchy for Order types
sealed interface Order permits StandardOrder, PriorityOrder, BulkOrder {
    String orderId();
    Customer customer();
    List<OrderItem> items();
    LocalDateTime orderTime();
    OrderStatus status();
    double totalAmount();
}

// Record for Customer (immutable data carrier)
record Customer(String customerId, String name, String email, CustomerTier tier) {
    // Compact constructor for validation
    public Customer {
        Objects.requireNonNull(customerId, "Customer ID cannot be null");
        Objects.requireNonNull(name, "Name cannot be null");
        if (!email.contains("@")) {
            throw new IllegalArgumentException("Invalid email");
        }
    }
}

// Enum for customer tiers
enum CustomerTier {
    BRONZE(0.0), SILVER(0.05), GOLD(0.10), PLATINUM(0.15);
    
    private final double discount;
    
    CustomerTier(double discount) {
        this.discount = discount;
    }
    
    public double getDiscount() {
        return discount;
    }
}

// Record for OrderItem
record OrderItem(String productId, String productName, int quantity, double price) {
    public OrderItem {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
        if (price < 0) throw new IllegalArgumentException("Price cannot be negative");
    }
    
    public double subtotal() {
        return quantity * price;
    }
}

// Enum for order status
enum OrderStatus {
    PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED
}

// Record implementations of Order interface
record StandardOrder(
    String orderId,
    Customer customer,
    List<OrderItem> items,
    LocalDateTime orderTime,
    OrderStatus status
) implements Order {
    @Override
    public double totalAmount() {
        double subtotal = items.stream()
            .mapToDouble(OrderItem::subtotal)
            .sum();
        return subtotal * (1 - customer.tier().getDiscount());
    }
}

record PriorityOrder(
    String orderId,
    Customer customer,
    List<OrderItem> items,
    LocalDateTime orderTime,
    OrderStatus status,
    double expressCharge
) implements Order {
    @Override
    public double totalAmount() {
        double subtotal = items.stream()
            .mapToDouble(OrderItem::subtotal)
            .sum();
        return subtotal * (1 - customer.tier().getDiscount()) + expressCharge;
    }
}

record BulkOrder(
    String orderId,
    Customer customer,
    List<OrderItem> items,
    LocalDateTime orderTime,
    OrderStatus status,
    double bulkDiscount
) implements Order {
    @Override
    public double totalAmount() {
        double subtotal = items.stream()
            .mapToDouble(OrderItem::subtotal)
            .sum();
        double tierDiscount = customer.tier().getDiscount();
        return subtotal * (1 - tierDiscount) * (1 - bulkDiscount);
    }
}

// ===============================================
// JAVA 21: PATTERN MATCHING FOR SWITCH
// ===============================================

class OrderProcessor {
    
    // Modern pattern matching with when clauses
    public String processOrder(Order order) {
        return switch (order) {
            case StandardOrder so -> 
                "Processing standard order: " + so.orderId() + 
                " | Amount: $" + String.format("%.2f", so.totalAmount());
                
            case PriorityOrder po when po.expressCharge() > 50 -> 
                "High-priority express order: " + po.orderId() + 
                " | Express charge: $" + po.expressCharge() +
                " | Total: $" + String.format("%.2f", po.totalAmount());
                
            case PriorityOrder po -> 
                "Priority order: " + po.orderId() + 
                " | Total: $" + String.format("%.2f", po.totalAmount());
                
            case BulkOrder bo when bo.items().size() > 100 -> 
                "Large bulk order: " + bo.orderId() + 
                " | Items: " + bo.items().size() +
                " | Discount: " + (bo.bulkDiscount() * 100) + "%" +
                " | Total: $" + String.format("%.2f", bo.totalAmount());
                
            case BulkOrder bo -> 
                "Bulk order: " + bo.orderId() + 
                " | Total: $" + String.format("%.2f", bo.totalAmount());
                
            case null -> "Invalid order: null";
        };
    }
    
    // Record pattern matching (Java 21)
    public double calculateShippingCost(Order order) {
        return switch (order) {
            case PriorityOrder(var id, Customer(_, _, _, var tier), var items, _, _, var express) 
                when tier == CustomerTier.PLATINUM -> 0.0; // Free shipping for platinum
                
            case PriorityOrder po -> po.expressCharge();
            
            case BulkOrder bo when bo.items().size() > 50 -> 0.0; // Free for large bulk
            
            case Order o -> o.totalAmount() > 100 ? 0.0 : 9.99;
        };
    }
}

// ===============================================
// JAVA 8: FUNCTIONAL INTERFACES & LAMBDAS
// ===============================================

@FunctionalInterface
interface OrderValidator {
    ValidationResult validate(Order order);
    
    // Default method
    default OrderValidator and(OrderValidator other) {
        return order -> {
            ValidationResult result = this.validate(order);
            return result.isValid() ? other.validate(order) : result;
        };
    }
}

record ValidationResult(boolean isValid, String message) {
    public static ValidationResult valid() {
        return new ValidationResult(true, "Valid");
    }
    
    public static ValidationResult invalid(String message) {
        return new ValidationResult(false, message);
    }
}

class OrderValidators {
    public static OrderValidator hasItems() {
        return order -> order.items().isEmpty() 
            ? ValidationResult.invalid("Order must have at least one item")
            : ValidationResult.valid();
    }
    
    public static OrderValidator minimumAmount(double minAmount) {
        return order -> order.totalAmount() >= minAmount
            ? ValidationResult.valid()
            : ValidationResult.invalid("Order total below minimum: $" + minAmount);
    }
    
    public static OrderValidator validCustomer() {
        return order -> order.customer() != null && order.customer().customerId() != null
            ? ValidationResult.valid()
            : ValidationResult.invalid("Invalid customer information");
    }
}

// ===============================================
// JAVA 8: STREAM API & COLLECTORS
// ===============================================

class OrderAnalytics {
    
    // Complex stream operations with multiple collectors
    public Map<CustomerTier, DoubleSummaryStatistics> analyzeOrdersByTier(List<Order> orders) {
        return orders.stream()
            .collect(groupingBy(
                order -> order.customer().tier(),
                summarizingDouble(Order::totalAmount)
            ));
    }
    
    // Teeing collector (Java 12)
    public record SalesReport(double totalRevenue, long orderCount, double averageOrderValue) {}
    
    public SalesReport generateSalesReport(List<Order> orders) {
        return orders.stream()
            .collect(teeing(
                summingDouble(Order::totalAmount),
                counting(),
                (total, count) -> new SalesReport(
                    total, 
                    count, 
                    count > 0 ? total / count : 0.0
                )
            ));
    }
    
    // Find top N customers by spending
    public List<Customer> getTopCustomers(List<Order> orders, int n) {
        return orders.stream()
            .collect(groupingBy(
                Order::customer,
                summingDouble(Order::totalAmount)
            ))
            .entrySet().stream()
            .sorted(Map.Entry.<Customer, Double>comparingByValue().reversed())
            .limit(n)
            .map(Map.Entry::getKey)
            .toList(); // Java 16+ - immutable list
    }
    
    // Partition orders by amount
    public Map<Boolean, List<Order>> partitionHighValueOrders(
        List<Order> orders, double threshold) {
        
        return orders.stream()
            .collect(partitioningBy(order -> order.totalAmount() > threshold));
    }
    
    // Custom collector example
    public String generateOrderSummary(List<Order> orders) {
        return orders.stream()
            .map(order -> order.orderId() + ": $" + 
                 String.format("%.2f", order.totalAmount()))
            .collect(Collectors.joining(", ", "[", "]"));
    }
    
    // flatMap example - get all products ordered
    public Set<String> getAllProductsOrdered(List<Order> orders) {
        return orders.stream()
            .flatMap(order -> order.items().stream())
            .map(OrderItem::productId)
            .collect(toSet());
    }
    
    // Advanced: Find orders with specific product
    public List<Order> findOrdersWithProduct(List<Order> orders, String productId) {
        return orders.stream()
            .filter(order -> order.items().stream()
                .anyMatch(item -> item.productId().equals(productId)))
            .toList();
    }
}

// ===============================================
// JAVA 21: VIRTUAL THREADS & CONCURRENCY
// ===============================================

class OrderProcessingService {
    
    // Process orders concurrently using virtual threads
    public CompletableFuture<List<String>> processOrdersConcurrently(
        List<Order> orders, OrderProcessor processor) {
        
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<String>> futures = orders.stream()
                .map(order -> CompletableFuture.supplyAsync(
                    () -> {
                        // Simulate processing time
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return processor.processOrder(order);
                    },
                    executor
                ))
                .toList();
            
            return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                    .map(CompletableFuture::join)
                    .toList());
        }
    }
    
    // Structured concurrency pattern (simulated)
    public Map<String, Object> processOrderWithMultipleSteps(Order order) 
        throws InterruptedException, ExecutionException {
        
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            
            Future<Boolean> inventoryCheck = executor.submit(() -> {
                Thread.sleep(50);
                return true; // Simulated inventory check
            });
            
            Future<Boolean> paymentProcessing = executor.submit(() -> {
                Thread.sleep(100);
                return true; // Simulated payment processing
            });
            
            Future<String> shippingLabel = executor.submit(() -> {
                Thread.sleep(75);
                return "SHIP-" + order.orderId();
            });
            
            return Map.of(
                "inventoryAvailable", inventoryCheck.get(),
                "paymentSuccessful", paymentProcessing.get(),
                "shippingLabel", shippingLabel.get()
            );
        }
    }
}

// ===============================================
// JAVA 8: OPTIONAL & NULL SAFETY
// ===============================================

class OrderService {
    private final Map<String, Order> orderCache = new ConcurrentHashMap<>();
    
    // Optional to avoid null returns
    public Optional<Order> findOrderById(String orderId) {
        return Optional.ofNullable(orderCache.get(orderId));
    }
    
    // Chaining optionals
    public Optional<String> getCustomerEmail(String orderId) {
        return findOrderById(orderId)
            .map(Order::customer)
            .map(Customer::email);
    }
    
    // orElse vs orElseGet demonstration
    public Order getOrderOrDefault(String orderId) {
        return findOrderById(orderId)
            .orElseGet(() -> createDefaultOrder()); // Lazy evaluation
    }
    
    private Order createDefaultOrder() {
        System.out.println("Creating default order...");
        return new StandardOrder(
            "DEFAULT",
            new Customer("C000", "Guest", "guest@example.com", CustomerTier.BRONZE),
            List.of(),
            LocalDateTime.now(),
            OrderStatus.PENDING
        );
    }
    
    // Optional with filter
    public Optional<Order> findHighValueOrder(String orderId, double minAmount) {
        return findOrderById(orderId)
            .filter(order -> order.totalAmount() >= minAmount);
    }
}

// ===============================================
// JAVA 8: DATE/TIME API
// ===============================================

class OrderDateUtils {
    
    public static boolean isWithinBusinessHours(LocalDateTime orderTime) {
        LocalTime time = orderTime.toLocalTime();
        return !time.isBefore(LocalTime.of(9, 0)) && 
               !time.isAfter(LocalTime.of(17, 0));
    }
    
    public static long calculateBusinessDays(LocalDateTime start, LocalDateTime end) {
        LocalDate startDate = start.toLocalDate();
        LocalDate endDate = end.toLocalDate();
        
        return Stream.iterate(startDate, date -> date.plusDays(1))
            .limit(ChronoUnit.DAYS.between(startDate, endDate) + 1)
            .filter(date -> {
                DayOfWeek day = date.getDayOfWeek();
                return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
            })
            .count();
    }
    
    public static String formatOrderTime(LocalDateTime orderTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return orderTime.format(formatter);
    }
    
    public static Duration timeSinceOrder(Order order) {
        return Duration.between(order.orderTime(), LocalDateTime.now());
    }
    
    public static List<Order> getOrdersInDateRange(
        List<Order> orders, LocalDate startDate, LocalDate endDate) {
        
        return orders.stream()
            .filter(order -> {
                LocalDate orderDate = order.orderTime().toLocalDate();
                return !orderDate.isBefore(startDate) && !orderDate.isAfter(endDate);
            })
            .toList();
    }
}

// ===============================================
// JAVA 21: SEQUENCED COLLECTIONS
// ===============================================

class RecentOrdersCache {
    // LinkedHashMap maintains insertion order
    private final SequencedMap<String, Order> recentOrders = new LinkedHashMap<>();
    private static final int MAX_SIZE = 100;
    
    public void addOrder(Order order) {
        recentOrders.put(order.orderId(), order);
        
        // Remove oldest if exceeds max size
        while (recentOrders.size() > MAX_SIZE) {
            recentOrders.pollFirstEntry();
        }
    }
    
    public Optional<Order> getMostRecentOrder() {
        return Optional.ofNullable(recentOrders.lastEntry())
            .map(Map.Entry::getValue);
    }
    
    public Optional<Order> getOldestOrder() {
        return Optional.ofNullable(recentOrders.firstEntry())
            .map(Map.Entry::getValue);
    }
    
    public SequencedMap<String, Order> getReversedView() {
        return recentOrders.reversed();
    }
}

// ===============================================
// MAIN DEMO CLASS
// ===============================================

public class OrderManagementSystem {
    
    public static void main(String[] args) throws Exception {
        System.out.println("=== Java 8-21 Features Demonstration ===\n");
        
        // Create sample data
        List<Order> orders = createSampleOrders();
        
        // 1. PATTERN MATCHING DEMO
        System.out.println("1. PATTERN MATCHING FOR SWITCH (Java 21):");
        OrderProcessor processor = new OrderProcessor();
        orders.forEach(order -> System.out.println(processor.processOrder(order)));
        
        // 2. STREAM API DEMO
        System.out.println("\n2. STREAM API & ANALYTICS:");
        OrderAnalytics analytics = new OrderAnalytics();
        
        Map<CustomerTier, DoubleSummaryStatistics> tierStats = 
            analytics.analyzeOrdersByTier(orders);
        tierStats.forEach((tier, stats) -> 
            System.out.printf("%s: Count=%d, Total=$%.2f, Avg=$%.2f%n",
                tier, stats.getCount(), stats.getSum(), stats.getAverage()));
        
        // 3. SALES REPORT WITH TEEING COLLECTOR
        System.out.println("\n3. SALES REPORT (Teeing Collector):");
        OrderAnalytics.SalesReport report = analytics.generateSalesReport(orders);
        System.out.printf("Total Revenue: $%.2f | Orders: %d | Avg: $%.2f%n",
            report.totalRevenue(), report.orderCount(), report.averageOrderValue());
        
        // 4. TOP CUSTOMERS
        System.out.println("\n4. TOP 3 CUSTOMERS:");
        analytics.getTopCustomers(orders, 3)
            .forEach(customer -> System.out.println("  - " + customer.name()));
        
        // 5. VIRTUAL THREADS DEMO
        System.out.println("\n5. VIRTUAL THREADS PROCESSING:");
        OrderProcessingService service = new OrderProcessingService();
        long startTime = System.currentTimeMillis();
        
        CompletableFuture<List<String>> future = 
            service.processOrdersConcurrently(orders, processor);
        List<String> results = future.get();
        
        long endTime = System.currentTimeMillis();
        System.out.printf("Processed %d orders in %d ms using virtual threads%n",
            results.size(), endTime - startTime);
        
        // 6. OPTIONAL DEMO
        System.out.println("\n6. OPTIONAL & NULL SAFETY:");
        OrderService orderService = new OrderService();
        orders.forEach(o -> orderService.findOrderById(o.orderId()));
        
        orderService.getCustomerEmail("ORD001")
            .ifPresentOrElse(
                email -> System.out.println("Customer email: " + email),
                () -> System.out.println("Order not found")
            );
        
        // 7. DATE/TIME API
        System.out.println("\n7. DATE/TIME OPERATIONS:");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime weekAgo = now.minusDays(7);
        long businessDays = OrderDateUtils.calculateBusinessDays(weekAgo, now);
        System.out.println("Business days in last week: " + businessDays);
        
        // 8. VALIDATION WITH FUNCTIONAL COMPOSITION
        System.out.println("\n8. FUNCTIONAL VALIDATION:");
        OrderValidator validator = OrderValidators.validCustomer()
            .and(OrderValidators.hasItems())
            .and(OrderValidators.minimumAmount(10.0));
        
        orders.forEach(order -> {
            ValidationResult result = validator.validate(order);
            System.out.printf("%s: %s%n", order.orderId(), 
                result.isValid() ? "VALID" : "INVALID - " + result.message());
        });
        
        System.out.println("\n=== Demo Complete ===");
    }
    
    private static List<Order> createSampleOrders() {
        Customer c1 = new Customer("C001", "Alice Johnson", "alice@example.com", 
            CustomerTier.PLATINUM);
        Customer c2 = new Customer("C002", "Bob Smith", "bob@example.com", 
            CustomerTier.GOLD);
        Customer c3 = new Customer("C003", "Carol White", "carol@example.com", 
            CustomerTier.SILVER);
        
        List<OrderItem> items1 = List.of(
            new OrderItem("P001", "Laptop", 1, 1200.00),
            new OrderItem("P002", "Mouse", 2, 25.00)
        );
        
        List<OrderItem> items2 = List.of(
            new OrderItem("P003", "Keyboard", 5, 75.00)
        );
        
        List<OrderItem> items3 = List.of(
            new OrderItem("P004", "Monitor", 10, 300.00),
            new OrderItem("P005", "Cable", 50, 5.00)
        );
        
        return List.of(
            new StandardOrder("ORD001", c1, items1, 
                LocalDateTime.now().minusDays(2), OrderStatus.DELIVERED),
            new PriorityOrder("ORD002", c2, items2, 
                LocalDateTime.now().minusDays(1), OrderStatus.SHIPPED, 25.00),
            new BulkOrder("ORD003", c3, items3, 
                LocalDateTime.now(), OrderStatus.PROCESSING, 0.15)
        );
    }
}
