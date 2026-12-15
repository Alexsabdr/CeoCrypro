package model;

import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Trade {
    private Long id;
    private Long userId;
    private Long coinId;
    private TradeSide side;
    private BigDecimal amount;
    private BigDecimal price;
    private long createdAt;
    private Coin coin;

}
