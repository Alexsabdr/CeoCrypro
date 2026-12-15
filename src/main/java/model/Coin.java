package model;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Coin {
    private Long id;
    private String symbol;
    private String name;
    private String description;
    private Long iconFileId;
    private boolean active;
    private BigDecimal price;
    private BigDecimal volatility;
}
