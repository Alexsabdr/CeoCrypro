package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class CoinForm {
    private String id;
    private String symbol;
    private String name;
    private String description;
    private String price;
    private String volatility;
    private boolean active;
}
