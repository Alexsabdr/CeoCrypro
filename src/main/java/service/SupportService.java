package service;

import dto.ChatMessageDto;
import dto.TicketDto;
import model.TicketStatus;

import java.util.List;

public interface SupportService {

    TicketDto createTicket(Long userId, String subject, String text);

    List<TicketDto> getUserTickets(Long userId);

    List<TicketDto> getTickets(TicketStatus status);

    TicketDto getTicket(Long ticketId, Long userId, boolean isAdmin);

    List<ChatMessageDto> getMessages(Long ticketId, Long userId, boolean isAdmin, Long afterId);

    ChatMessageDto sendMessage(Long ticketId, Long userId, boolean isAdmin, String text, Long fileId);

    void closeTicket(Long ticketId, Long userId, boolean isAdmin);
}
