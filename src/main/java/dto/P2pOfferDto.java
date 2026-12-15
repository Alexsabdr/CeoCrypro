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
public class P2pOfferDto {
    private Long id;
    private String makerUsername;
    private String coinSymbol;
    private TradeSide side;
    private BigDecimal amount;
    private BigDecimal price;
    private BigDecimal totalUsdt;
    private boolean mine;
    private Date createdAt;
}
