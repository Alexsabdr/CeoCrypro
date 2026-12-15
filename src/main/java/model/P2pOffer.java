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
public class P2pOffer {
    private Long id;
    private Long makerId;
    private Long takerId;
    private Long coinId;
    private TradeSide side;
    private BigDecimal amount;
    private BigDecimal price;
    private OfferStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String makerUsername;
    private Coin coin;
}
