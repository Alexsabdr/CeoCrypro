package dto;

import lombok.*;
import model.PositionSide;
import model.PositionStatus;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class PositionDto {
    private Long id;
    private String coinSymbol;
    private PositionSide side;
    private int leverage;
    private BigDecimal margin;
    private BigDecimal entryPrice;
    private BigDecimal currentPrice;
    private BigDecimal amount;
    private BigDecimal pnl;
    private BigDecimal pnlPercent;
    private BigDecimal liquidationPrice;
    private PositionStatus status;
    private Date openedAt;
}
