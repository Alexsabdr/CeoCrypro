package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class AdminStatsDto {
    private long usersCount;
    private long tradesCount;
    private long blocksCount;
    private long openPositions;
    private long openOffers;
}
