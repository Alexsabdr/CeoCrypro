package dto;

import java.math.BigDecimal;

public record PricePoint(long time, BigDecimal price) {
}
