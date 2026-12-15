package dto;

import lombok.*;
import model.PositionStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PositionPnlResponse {
    private Long id;
    private String pnl;
    private String pnlPercent;
    private String liquidationPrice;
    private PositionStatus status;
}
