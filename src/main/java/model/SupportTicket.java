package model;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class SupportTicket {
    private User user;
    private Long id;
    private Long userId;
    private String subject;
    private TicketStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
}
