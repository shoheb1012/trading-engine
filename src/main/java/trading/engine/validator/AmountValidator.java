package trading.engine.validator;


import trading.engine.exception.AmountLimitExceededException;
import trading.engine.model.Order;
import trading.engine.model.TradeType;

public class AmountValidator implements Validator {

    @Override
    public void validate(Order order) throws AmountLimitExceededException {

        double orderValue = order.getOrderValue();

        TradeType tradeType = order.getTradeType();

        double maxAllowed = tradeType.getMaxOrderValue();

        if (orderValue > maxAllowed) {
            throw new AmountLimitExceededException(
                    "Trade Type "+tradeType+
                    " Order value " + orderValue + " exceeds max " + maxAllowed
            );
        }
    }

    @Override
    public String getValidatorName() {
        return "AmountValidator";
    }
}