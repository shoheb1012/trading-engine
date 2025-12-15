package trading.engine.matching;

import trading.engine.exception.DuplicateOrderException;
import trading.engine.model.Order;
import trading.engine.model.OrderType;
import trading.engine.model.TradeType;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class OrderBook {

    private final TradeType tradeType;

    private final PriorityQueue<Order> buyOrders;

    private final PriorityQueue<Order> sellOrders;

    // Quick lookup map for duplicate checking
    private final Map<String, Order> orderIndex;


    // ReadWriteLock for thread safety
    private final ReadWriteLock lock;

    public OrderBook(TradeType tradeType) {

        this.tradeType = tradeType;
        this.lock = new ReentrantReadWriteLock();
        this.orderIndex = new ConcurrentHashMap<>();

        // Buy orders: Higher price first, then FIFO (earlier timestamp)
        this.buyOrders = new PriorityQueue<>(
                Comparator.comparingDouble(Order::getPrice).reversed()
                        .thenComparing(Order::getTimestamp));

        // Sell orders: Lower price first, then FIFO (earlier timestamp)
        this.sellOrders = new PriorityQueue<>(
                Comparator.comparingDouble(Order::getPrice)
                        .thenComparing(Order::getTimestamp));

    }


    public void addOrder(Order order) throws DuplicateOrderException {
        if (order.getTradeType() != this.tradeType) {
            throw new IllegalArgumentException(
                    "Order " + order.getOrderId() +
                            " is " + order.getTradeType() +
                            ", but this book is for " + this.tradeType);
        }

        lock.writeLock().lock();
        try {
            // Check duplicate
            if (orderIndex.containsKey(order.getOrderId())) {
                throw new DuplicateOrderException("Duplicate order ID: " + order.getOrderId());
            }

            // Add to appropriate queue
            if (order.getOrderType() == OrderType.BUY) {
                buyOrders.offer(order);
            } else {
                sellOrders.offer(order);
            }

            orderIndex.put(order.getOrderId(), order);

        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get best buy order without removing (Read operation)
     */
    public Order peekBestBuy() {
        lock.readLock().lock();
        try {
            return buyOrders.peek();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get best sell order without removing (Read operation)
     */
    public Order peekBestSell() {
        lock.readLock().lock();
        try {
            return sellOrders.peek();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Remove and return best buy order (Write operation)
     */
    public Order pollBestBuy() {
        lock.writeLock().lock();
        try {
            Order order = buyOrders.poll();
            if (order != null) {
                orderIndex.remove(order.getOrderId());
            }
            return order;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Remove and return best sell order (Write operation)
     */
    public Order pollBestSell() {
        lock.writeLock().lock();
        try {
            Order order = sellOrders.poll();
            if (order != null) {
                orderIndex.remove(order.getOrderId());
            }
            return order;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Remove specific order (Write operation)
     */
    public boolean removeOrder(Order order) {
        lock.writeLock().lock();
        try {
            boolean removed;
            if (order.getOrderType() == OrderType.BUY) {
                removed = buyOrders.remove(order);
            } else {
                removed = sellOrders.remove(order);
            }

            if (removed) {
                orderIndex.remove(order.getOrderId());
            }
            return removed;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Get all buy orders (Read operation - defensive copy)
     */
    public List<Order> getBuyOrders() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(buyOrders);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get all sell orders (Read operation - defensive copy)
     */
    public List<Order> getSellOrders() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(sellOrders);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Check if order exists (Read operation)
     */
    public boolean containsOrder(String orderId) {
        lock.readLock().lock();
        try {
            return orderIndex.containsKey(orderId);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get total order count (Read operation)
     */
    public int size() {
        lock.readLock().lock();
        try {
            return buyOrders.size() + sellOrders.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get buy order count (Read operation)
     */
    public int buyOrderCount() {
        lock.readLock().lock();
        try {
            return buyOrders.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Get sell order count (Read operation)
     */
    public int sellOrderCount() {
        lock.readLock().lock();
        try {
            return sellOrders.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Check if empty (Read operation)
     */
    public boolean isEmpty() {
        lock.readLock().lock();
        try {
            return buyOrders.isEmpty() && sellOrders.isEmpty();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Clear all orders (Write operation)
     */
    public void clear() {
        lock.writeLock().lock();
        try {
            buyOrders.clear();
            sellOrders.clear();
            orderIndex.clear();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public TradeType getTradeType() {
        return tradeType;
    }

    @Override
    public String toString() {
        return String.format("OrderBook[%s]: %d buy, %d sell",
                tradeType, buyOrderCount(), sellOrderCount());
    }

    public List<Order> getAllOrders() {
        lock.readLock().lock();
        try {
            List<Order> allOrders = new ArrayList<>();
            allOrders.addAll(buyOrders);
            allOrders.addAll(sellOrders);
            return allOrders;
        } finally {
            lock.readLock().unlock();
        }
    }
}

