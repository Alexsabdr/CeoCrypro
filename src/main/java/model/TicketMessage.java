package model;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class TicketMessage {
    private User sender;
    private StoredFile file;
    private Long id;
    private Long ticketId;
    private Long senderId;
    private Long fileId;
    private String text;
    private LocalDateTime createdAt;
}
