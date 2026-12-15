package dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ChatMessageDto {
    private Long id;
    private String senderUsername;
    private boolean fromAdmin;
    private boolean mine;
    private String text;
    private Long fileId;
    private String fileName;
    private String createdAt;
}
