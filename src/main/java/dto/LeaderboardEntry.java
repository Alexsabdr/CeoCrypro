package dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class LeaderboardEntry {
    private int rank;
    private Long userId;
    private String username;
    private Long avatarFileId;
    private BigDecimal totalUsdt;
    private BigDecimal profitPercent;
}
