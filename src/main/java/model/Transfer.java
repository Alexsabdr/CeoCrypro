package model;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Transfer {
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String fromAddress;
    private String toAddress;
    private Long coinId;
    private BigDecimal amount;
    private Long blockId;
    private long createdAt;
    private Coin coin;
}
