import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import trading.engine.matching.MatchingEngine;
import trading.engine.matching.OrderBook;
import trading.engine.model.Order;
import trading.engine.model.OrderStatus;
import trading.engine.model.Trade;
import trading.engine.model.TradeType;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MatchingEngineTest {

    private OrderBook orderBook;
    private MatchingEngine matchingEngine;

    @BeforeEach
    void setUp() {
        orderBook = new OrderBook(TradeType.EQUITY);
        matchingEngine = new MatchingEngine(orderBook);
    }

    @Nested
    @DisplayName("Simple Matching Tests")
    class SimpleMatchingTests {

        @Test
        @DisplayName("Should match buy and sell orders with exact quantity")
        void testExactMatch() throws Exception {
            // Arrange
            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(100)
                    .build();

            Order sellOrder = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(100)
                    .build();

            orderBook.addOrder(buyOrder);
            orderBook.addOrder(sellOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(1, trades.size(), "Should execute exactly 1 trade");
            Trade trade = trades.get(0);

            assertEquals(buyOrder.getOrderId(), trade.getBuyOrderId());
            assertEquals(sellOrder.getOrderId(), trade.getSellOrderId());
            assertEquals(100, trade.getExecutedQuantity());
            assertEquals(95.0, trade.getExecutionPrice(), "Execution price should be sell price");

            // Both orders should be fully filled
            assertTrue(buyOrder.isFilled());
            assertTrue(sellOrder.isFilled());
            assertEquals(OrderStatus.FILLED, buyOrder.getStatus());
            assertEquals(OrderStatus.FILLED, sellOrder.getStatus());
        }

        @Test
        @DisplayName("Should not match if buy price < sell price")
        void testNoMatchWhenBuyPriceLowerThanSell() throws Exception {
            // Arrange
            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(90.0)  // Lower than sell
                    .quantity(100)
                    .build();

            Order sellOrder = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(100)
                    .build();

            orderBook.addOrder(buyOrder);
            orderBook.addOrder(sellOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(0, trades.size(), "Should not match when buy price < sell price");
            assertEquals(1, orderBook.buyOrderCount());
            assertEquals(1, orderBook.sellOrderCount());
            assertEquals(OrderStatus.PENDING, buyOrder.getStatus());
        }

        @Test
        @DisplayName("Should match when buy price equals sell price")
        void testMatchAtSamePrice() throws Exception {
            // Arrange
            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(50)
                    .build();

            Order sellOrder = TestOrderBuilder.newOrder()
                    .sell()
                    .price(100.0)
                    .quantity(50)
                    .build();

            orderBook.addOrder(buyOrder);
            orderBook.addOrder(sellOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(1, trades.size());
            assertEquals(100.0, trades.get(0).getExecutionPrice());
        }
    }

    @Nested
    @DisplayName("Partial Fill Tests")
    class PartialFillTests {

        @Test
        @DisplayName("Should handle partial fill - large buy matches small sell")
        void testPartialFill_LargeBuySmallSell() throws Exception {
            // Arrange
            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(1000)  // Large
                    .build();

            Order sellOrder = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(300)  // Small
                    .build();

            orderBook.addOrder(buyOrder);
            orderBook.addOrder(sellOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(1, trades.size());
            assertEquals(300, trades.get(0).getExecutedQuantity());

            // Buy order partially filled
            assertFalse(buyOrder.isFilled());
            assertEquals(OrderStatus.PARTIALLY_FILLED, buyOrder.getStatus());
            assertEquals(700, buyOrder.getRemainingQuantity());

            // Sell order fully filled
            assertTrue(sellOrder.isFilled());
            assertEquals(OrderStatus.FILLED, sellOrder.getStatus());
        }

        @Test
        @DisplayName("Should handle multiple partial fills for one order")
        void testMultiplePartialFills() throws Exception {
            // Arrange
            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(1000)
                    .build();

            Order sell1 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(300)
                    .timestamp(LocalDateTime.now().minusMinutes(2))
                    .build();

            Order sell2 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(96.0)
                    .quantity(400)
                    .timestamp(LocalDateTime.now().minusMinutes(1))
                    .build();

            Order sell3 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(97.0)
                    .quantity(300)
                    .timestamp(LocalDateTime.now())
                    .build();

            orderBook.addOrder(buyOrder);
            orderBook.addOrder(sell1);
            orderBook.addOrder(sell2);
            orderBook.addOrder(sell3);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(3, trades.size(), "Should execute 3 trades");

            // Verify execution quantities
            assertEquals(300, trades.get(0).getExecutedQuantity());
            assertEquals(400, trades.get(1).getExecutedQuantity());
            assertEquals(300, trades.get(2).getExecutedQuantity());

            // Buy order should be fully filled after 3 trades
            assertTrue(buyOrder.isFilled());
            assertEquals(0, buyOrder.getRemainingQuantity());
        }
    }

    @Nested
    @DisplayName("FIFO Matching Tests")
    class FIFOMatchingTests {

        @Test
        @DisplayName("Should match earlier order first at same price (FIFO)")
        void testFIFOAtSamePrice() throws Exception {
            // Arrange - Two sell orders at same price, different timestamps
            Order sell1 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(100)
                    .timestamp(LocalDateTime.now().minusMinutes(10))  // Earlier
                    .build();

            Order sell2 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)
                    .quantity(100)
                    .timestamp(LocalDateTime.now().minusMinutes(5))   // Later
                    .build();

            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(100)
                    .build();

            orderBook.addOrder(sell1);
            orderBook.addOrder(sell2);
            orderBook.addOrder(buyOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(1, trades.size());
            assertEquals(sell1.getOrderId(), trades.get(0).getSellOrderId(),
                    "Earlier order should match first");

            // sell1 should be filled, sell2 should still be in book
            assertTrue(sell1.isFilled());
            assertFalse(sell2.isFilled());
            assertEquals(1, orderBook.sellOrderCount());
        }

        @Test
        @DisplayName("Should match best price first, then FIFO within same price")
        void testPricePriorityThenFIFO() throws Exception {
            // Arrange
            Order sell1 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(96.0)
                    .quantity(50)
                    .timestamp(LocalDateTime.now().minusMinutes(10))
                    .build();

            Order sell2 = TestOrderBuilder.newOrder()
                    .sell()
                    .price(95.0)  // Better price
                    .quantity(50)
                    .timestamp(LocalDateTime.now().minusMinutes(5))  // Later timestamp
                    .build();

            Order buyOrder = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(50)
                    .build();

            orderBook.addOrder(sell1);
            orderBook.addOrder(sell2);
            orderBook.addOrder(buyOrder);

            // Act
            List<Trade> trades = matchingEngine.matchOrders();

            // Assert
            assertEquals(1, trades.size());
            assertEquals(sell2.getOrderId(), trades.get(0).getSellOrderId(),
                    "Better price should match first, regardless of timestamp");
            assertEquals(95.0, trades.get(0).getExecutionPrice());
        }
    }
}




