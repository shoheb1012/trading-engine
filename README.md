# Trading Order Matching Engine

A high-performance, thread-safe order matching engine that processes buy and sell orders across multiple trade types (EQUITY, FOREX, CRYPTO), validates them against business rules, and executes trades using price-time priority matching with support for partial fills.

## How to Run

1. Import project as Java project
2. Ensure JDK 17 is configured
3. Place CSV files in `data/` folder
4. Run `TradingEngineApplication.main()`
5. Check `reports/` folder for output files

## Output Files

### 1. executed_trades.csv
Contains all successful trade executions with full details.

### 2. unmatched_orders.csv
Contains orders still waiting in order books with reasons why they didn't match.

### 3. rejected_orders.csv
Contains invalid orders that failed validation with rejection reasons.

### 4. execution_summary.csv
High-level statistics and breakdown by trade type.

## Design Patterns

### 1. **Strategy Pattern** (Validation)

**Where**: Validator interface with multiple implementations

**Why**:
- Allows easy addition of new validation rules without modifying existing code
- Each validator handles a single responsibility (SRP)
- Validators can be composed and reordered flexibly


### 2. **Builder Pattern** (Object Creation)
**Where**: Order.Builder, Trade.Builder

**Why**:
- Orders and trades have many fields (8-10 parameters)
- Provides readable, maintainable object construction
- Built-in validation before object creation
- Immutability of core properties


### 3. **Facade Pattern** (Simplified Interface)
**Where**: `OrderProcessor`

**Why**:
- Hides complexity of validation, order book management, and matching
- Provides single entry point for order processing
- Coordinates multiple subsystems (validation, matching, reporting)


### 4. **Result Object Pattern** (Return Multiple Values)
**Where**: `ValidationResult`, `ProcessingResult`, `ConcurrentSubmissionResult`

**Why**:
- Returns multiple pieces of information from methods
- Provides type-safe access to results
- Enables detailed error reporting and metrics


## Design Principles (SOLID)

### Single Responsibility Principle (SRP)
- Each validator handles one validation rule
- OrderBook manages order storage and retrieval
- MatchingEngine handles only matching logic

### Open/Closed Principle (OCP)
- New validators can be added without modifying ValidationService
- New trade types can be added via enum extension
- New matching strategies can be implemented by extending MatchingEngine

### Liskov Substitution Principle (LSP)
- All validators implement Validator interface consistently

### Interface Segregation Principle (ISP)
- Validator interface is minimal
- Clients depend only on interfaces they use

### Dependency Inversion Principle (DIP)
- High-level modules (OrderProcessor) depend on abstractions (Validator interface)
- Not on concrete implementations (CountryValidator)



## Concurrency Approach

### Thread-Safety Mechanisms

#### 1. **ReadWriteLock in OrderBook**

private final ReadWriteLock lock = new ReentrantReadWriteLock();


**Why ReadWriteLock?**
- **Multiple concurrent readers**: Many threads can read order book simultaneously (e.g., viewing best buy/sell prices)
- **Exclusive writer**: Only one thread can modify (add/remove orders) at a time
- **Better performance**: More scalable than simple `synchronized` for read-heavy workloads

**Usage**:
- **Read operations**: `peekBestBuy()`, `getBuyOrders()`, `size()` use `readLock()`
- **Write operations**: `addOrder()`, use `writeLock()`

#### 2. **ReentrantLock in MatchingEngine**

private final ReentrantLock matchingLock = new ReentrantLock();


**Why**:
- Ensures matching process is atomic
- Prevents race conditions when updating order quantities
- Single thread matches orders at a time per order book

#### 3. **ConcurrentHashMap for Order Indexing**

private final Map<String, Order> orderIndex = new ConcurrentHashMap<>();


**Why**:
- Thread-safe without external synchronization
- O(1) lookup for duplicate detection
- High concurrency performance

#### 4. **Synchronized Methods in Order Class**

public synchronized void reduceQuantity(int matchedQuantity)

**Why**:
- Prevents race conditions when multiple threads update order quantity
- Ensures atomic status transitions (PENDING → PARTIALLY_FILLED → FILLED)

#### 5. **AtomicInteger for Counters**
```java
private final AtomicInteger successCount = new AtomicInteger(0);
```

**Why**:
- Lock-free thread-safe counters
- Better performance than synchronized counters
- Used in concurrent order submission tracking

### Concurrency Testing
The system is tested with **100 concurrent threads** submitting orders simultaneously using `ExecutorService`:

ExecutorService executor = Executors.newFixedThreadPool(100);
// Submit 10,000+ orders concurrently


### Validation Rules

**Approved Countries** | US, UK, IN, SG, JP, DE, FR |
**EQUITY Max Value** | $100,000 (price × quantity) |
**FOREX Max Value** | $500,000 (price × quantity) |
**CRYPTO Max Value** | $50,000 (price × quantity) |
**Required Fields** | All fields must be non-null and valid |
**Price & Quantity** | Must be positive numbers |

### Matching Rules

1. **Same Trade Type**: Orders only match within same trade type (EQUITY with EQUITY, etc.)
2. **Price Condition**: Buy price ≥ Sell price
3. **FIFO Priority**: Earlier orders matched first at same price level
4. **Partial Fills**: Orders can match with multiple counterparties
5. **Execution Price**: Sell order price (standard market practice)


## Testing

### Test Coverage

The system includes comprehensive tests covering:

#### 1. **Unit Tests**
-  Order validation (country, amount, data)
-  Order matching logic (price-time priority)
-  Partial fill scenarios
-  Order status transitions


#### 2. **Concurrency Tests**
-  100 threads submitting orders simultaneously
-  No race conditions in order book
-  Duplicate detection under concurrent access
-  Data consistency verification


## Project Structure

trading-engine/
├── src/
│   ├── main/java/com/trading/engine/
│   │   ├── model/                      # Domain entities
│   │   │   ├── Order.java
│   │   │   ├── Trade.java
│   │   │   ├── TradeType.java
│   │   │   ├── OrderType.java
│   │   │   └── OrderStatus.java
│   │   │
│   │   ├── validator/                  # Validation layer
│   │   │   ├── Validator.java
│   │   │   ├── CountryValidator.java
│   │   │   ├── AmountValidator.java
│   │   │   ├── DataValidator.java
│   │   │   ├── ValidationService.java
│   │   │   └── ValidationResult.java
│   │   │
│   │   ├── matching/                   # Matching engine
│   │   │   ├── OrderBook.java
│   │   │   ├── OrderBookManager.java
│   │   │   └── MatchingEngine.java
|   |   |   └── ProcessingResult.java
|   |   |   └── OrderProcessor.java
│   │   │
│   │   ├── service/                    # Business services
│   │   │   └── ReportGenerator.java
│   │   │
│   │   ├── util/                       # Utilities
│   │   │   ├── OrderCSVReader.java
│   │   │   ├── CSVWriter.java
│   │   │   ├── DateTimeUtil.java
│   │   │   └── ConcurrentOrderSubmitter.java
│   │   │   └── ConcurrentOrderSubmissionResult.java

│   │   ├── exception/                  # Custom exceptions
│   │   │   ├── OrderException.java
│   │   │   ├── InvalidCountryException.java
│   │   │   ├── AmountLimitExceededException.java
│   │   │   ├── InvalidOrderDataException.java
│   │   │   └── DuplicateOrderException.java
│   │   │
│   │   └── TradingEngineApplication.java  # Main entry point
│   │
│   └── test/java/com/trading/engine/      # Test cases
│
├── data/                                   # Input CSV files
│   ├── buy_orders.csv
│   └── sell_orders.csv
│
├── reports/                                # Output CSV files
│   ├── executed_trades.csv
│   ├── unmatched_orders.csv
│   ├── rejected_orders.csv
│   └── execution_summary.csv
│
├── pom.xml                                 # Maven configuration
└── README.md                               # This file
