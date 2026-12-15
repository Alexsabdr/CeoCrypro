package dto;

import java.math.BigDecimal;

public record Candle(long time, BigDecimal open, BigDecimal high, BigDecimal low, BigDecimal close) {
}
