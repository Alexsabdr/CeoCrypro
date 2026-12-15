package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ChainCheckResult {
    private boolean valid;
    private int checkedBlocks;
    private Long brokenBlockId;
    private String message;
}
