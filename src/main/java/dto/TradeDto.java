package dto;

import lombok.*;
import model.TradeSide;

import java.math.BigDecimal;
import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TradeDto {
    private Long id;
    private String coinSymbol;
    private TradeSide side;
    private BigDecimal amount;
    private BigDecimal price;
    private BigDecimal total;
    private Date createdAt;
}
