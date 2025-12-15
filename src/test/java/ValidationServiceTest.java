import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;
import trading.engine.model.Order;
import trading.engine.validator.ValidationResult;
import trading.engine.validator.ValidationService;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Order Validation Tests")
public class ValidationServiceTest {

    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
    }

    @Nested
    @DisplayName("Country Validation Tests")
    class CountryValidationTests {

        @Test
        @DisplayName("Should accept order from approved country (US)")
        void testApprovedCountry_US() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .country("US")
                    .build();

            ValidationResult result = validationService.validate(order);
            assertTrue(result.isValid(), "Order from US should be valid");
        }

        @Test
        @DisplayName("Should accept orders from all approved countries")
        void testAllApprovedCountries() {
            String[] approvedCountries = {"US", "UK", "IN", "SG", "JP", "DE", "FR"};

            for (String country : approvedCountries) {
                Order order = TestOrderBuilder.newOrder()
                        .buy()
                        .country(country)
                        .build();

                ValidationResult result = validationService.validate(order);
                assertTrue(result.isValid(),
                        "Order from " + country + " should be valid");
            }
        }

        @Test
        @DisplayName("Should reject order from non-approved country (CN)")
        void testNonApprovedCountry() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .country("CN")
                    .build();

            ValidationResult result = validationService.validate(order);
            assertFalse(result.isValid(), "Order from CN should be rejected");
            assertEquals("CountryValidator", result.getValidatorName());
            assertTrue(result.getErrorMessage().contains("CN"));
        }

        @Test
        @DisplayName("Should reject order with null country code")
        void testNullCountryCode() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .country(null)
                    .build();

            ValidationResult result = validationService.validate(order);
            assertFalse(result.isValid());
        }
    }

    @Nested
    @DisplayName("Amount Validation Tests")
    class AmountValidationTests {

        @Test
        @DisplayName("Should accept EQUITY order within limit (100,000)")
        void testEquityWithinLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .equity()
                    .price(100.0)
                    .quantity(999)  // 99,900 < 100,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertTrue(result.isValid(), "EQUITY order within limit should be valid");
        }

        @Test
        @DisplayName("Should reject EQUITY order exceeding limit (100,000)")
        void testEquityExceedingLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .equity()
                    .price(200.0)
                    .quantity(600)  // 120,000 > 100,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertFalse(result.isValid(), "EQUITY order exceeding limit should be rejected");
            assertEquals("AmountValidator", result.getValidatorName());
        }

        @Test
        @DisplayName("Should accept FOREX order within limit (500,000)")
        void testForexWithinLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .forex()
                    .price(5.0)
                    .quantity(99999)  // 499,995 < 500,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertTrue(result.isValid(), "FOREX order within limit should be valid");
        }

        @Test
        @DisplayName("Should reject FOREX order exceeding limit (500,000)")
        void testForexExceedingLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .forex()
                    .price(10.0)
                    .quantity(60000)  // 600,000 > 500,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertFalse(result.isValid());
        }

        @Test
        @DisplayName("Should accept CRYPTO order within limit (50,000)")
        void testCryptoWithinLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .crypto()
                    .price(1000.0)
                    .quantity(49)  // 49,000 < 50,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("Should reject CRYPTO order exceeding limit (50,000)")
        void testCryptoExceedingLimit() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .crypto()
                    .price(2000.0)
                    .quantity(30)  // 60,000 > 50,000
                    .build();

            ValidationResult result = validationService.validate(order);
            assertFalse(result.isValid());
        }
    }

    @Nested
    @DisplayName("Data Validation Tests")
    class DataValidationTests {

        @Test
        @DisplayName("Should accept valid order with all fields")
        void testValidOrder() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .price(100.0)
                    .quantity(50)
                    .build();

            ValidationResult result = validationService.validate(order);
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("Should reject order with negative price")
        void testNegativePrice() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .price(-50.0)
                    .build();

            ValidationResult result = validationService.validate(order);

            assertFalse(result.isValid());
            assertEquals("Price must be positive Order Id" + order.getOrderId() + " got the Price" + order.getPrice(),
                    result.getErrorMessage());
        }

        @Test
        @DisplayName("Should reject order with zero quantity")
        void testZeroQuantity() {
            Order order = TestOrderBuilder.newOrder()
                    .buy()
                    .quantity(0)
                    .build();

            ValidationResult result = validationService.validate(order);

            assertFalse(result.isValid());
            assertEquals("Quantity must be positive for order  Got: "+
                    order.getOrderId()+" got quantity "+order.getQuantity(),result.getErrorMessage());


        }

    }
}

