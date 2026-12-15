package repository;

import model.TicketMessage;

import java.sql.Connection;
import java.util.List;

public interface TicketMessageRepository {
    void save(TicketMessage message);
    void save(Connection connection, TicketMessage message);
    List<TicketMessage> findByTicket(Long ticketId);
    List<TicketMessage> findAfter(Long ticketId, Long afterId);
}
