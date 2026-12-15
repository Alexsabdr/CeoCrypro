package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WatchlistResponse {
    private Long coinId;
    private boolean inWatchlist;
}
