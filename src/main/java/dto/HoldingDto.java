package dto;

import lombok.*;
import model.Coin;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class HoldingDto {
    private Coin coin;
    private BigDecimal amount;
    private BigDecimal valueUsdt;
    private BigDecimal sharePercent;
}
