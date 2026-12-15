package model;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Wallet {
    private Long userId;
    private Long coinId;
    private BigDecimal amount;
    private Coin coin;
}
