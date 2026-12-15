package repository;

import model.SupportTicket;
import model.TicketStatus;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository {
    void save(SupportTicket ticket);
    void save(Connection connection, SupportTicket ticket);
    Optional<SupportTicket> findById(Long id);
    List<SupportTicket> findByUser(Long userId);
    List<SupportTicket> findAll();
    List<SupportTicket> findByStatus(TicketStatus status);
    void updateStatus(Long id, TicketStatus status);
    void updateStatus(Connection connection, Long id, TicketStatus status);
    void close(Long id);
}
