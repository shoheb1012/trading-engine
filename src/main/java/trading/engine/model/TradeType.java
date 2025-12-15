package trading.engine.model;

public enum TradeType {

    EQUITY(100000.0),    // Max order value: 100,000
    FOREX(500000.0),     // Max order value: 500,000
    CRYPTO(50000.0);     // Max order value: 50,000

    private final double maxOrderValue;

    TradeType(double maxOrderValue) {
        this.maxOrderValue = maxOrderValue;
    }

    public double getMaxOrderValue() {
        return maxOrderValue;
    }

}
