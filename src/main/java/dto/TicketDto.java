package dto;

import lombok.*;
import model.TicketStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class TicketDto {
    private Long id;
    private String subject;
    private TicketStatus status;
    private String username;
    private String createdAt;
}
