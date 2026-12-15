package model;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Position {
    private Long id;
    private Long userId;
    private Long coinId;
    private PositionSide side;
    private int leverage;
    private BigDecimal margin;
    private BigDecimal entryPrice;
    private PositionStatus status;
    private BigDecimal closePrice;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;
    private Coin coin;
}
