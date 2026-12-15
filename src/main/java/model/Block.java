package model;

import lombok.*;
import java.util.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class Block {
    private Long id;
    private String prevHash;
    private String hash;
    private long nonce;
    private long createdAt;

}
