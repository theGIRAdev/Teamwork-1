package ru.skypro.recommendation.model;

public enum ComparisonOperator {
    GREATER(">") {
        @Override
        public boolean compare(long left, long right) {
            return left > right;
        }
    },
    LESS("<") {
        @Override
        public boolean compare(long left, long right) {
            return left < right;
        }
    },
    EQUAL("=") {
        @Override
        public boolean compare(long left, long right) {
            return left == right;
        }
    },
    GREATER_OR_EQUAL(">=") {
        @Override
        public boolean compare(long left, long right) {
            return left >= right;
        }
    },
    LESS_OR_EQUAL("<=") {
        @Override
        public boolean compare(long left, long right) {
            return left <= right;
        }
    };

    private final String symbol;

    ComparisonOperator(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public abstract boolean compare(long left, long right);

    public static ComparisonOperator fromSymbol(String symbol) {
        for (ComparisonOperator operator : values()) {
            if (operator.symbol.equals(symbol)) {
                return operator;
            }
        }
        throw new IllegalArgumentException("Unknown comparison operator: " + symbol);
    }
}
