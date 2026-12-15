package dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class PortfolioDto {
    private List<HoldingDto> holdings;
    private BigDecimal totalUsdt;
    private BigDecimal profitUsdt;
    private BigDecimal profitPercent;
}
