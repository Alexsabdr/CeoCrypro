package dto;

import lombok.*;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class BlockDto {
    private Long id;
    private String hash;
    private String prevHash;
    private long nonce;
    private Date createdAt;
    private int transfersCount;
}
