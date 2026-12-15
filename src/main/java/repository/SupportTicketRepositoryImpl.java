package repository;

import exception.DatabaseException;
import model.SupportTicket;
import model.TicketStatus;
import model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupportTicketRepositoryImpl implements SupportTicketRepository {

    private static final String SQL_BASE =
            "select t.id, t.user_id, t.subject, t.status, t.created_at, t.closed_at, u.username " +
            "from support_tickets t join users u on u.id = t.user_id";

    private static final String SQL_INSERT = "insert into support_tickets (user_id, subject) values (?, ?) returning id, status, created_at";
    private static final String SQL_FIND_BY_ID = SQL_BASE + " where t.id = ?";
    private static final String SQL_FIND_BY_USER = SQL_BASE + " where t.user_id = ? order by t.created_at desc, t.id desc";
    private static final String SQL_FIND_ALL = SQL_BASE + " order by t.created_at desc, t.id desc";
    private static final String SQL_FIND_BY_STATUS = SQL_BASE + " where t.status = ? order by t.created_at desc, t.id desc";
    private static final String SQL_UPDATE = "update support_tickets set status = ? where id = ?";
    private static final String SQL_CLOSE = "update support_tickets set status = 'CLOSED', closed_at = now() where id = ?";

    private final DataSource dataSource;

    public SupportTicketRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(SupportTicket ticket) {
        try (Connection connection = dataSource.getConnection()) {
            save(connection, ticket);
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения обращения", e);
        }
    }

    @Override
    public void save(Connection connection, SupportTicket ticket) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, ticket.getUserId());
            statement.setString(2, ticket.getSubject());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    ticket.setId(resultSet.getLong("id"));
                    ticket.setStatus(TicketStatus.valueOf(resultSet.getString("status")));
                    ticket.setCreatedAt(resultSet.getObject("created_at", LocalDateTime.class));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения обращения", e);
        }
    }

    @Override
    public Optional<SupportTicket> findById(Long id) {
        if (id == null) return Optional.empty();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTicket(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка поиска обращения", e);
        }
    }

    @Override
    public List<SupportTicket> findByUser(Long userId) {
        List<SupportTicket> tickets = new ArrayList<>();
        if (userId == null) return tickets;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tickets.add(mapTicket(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки обращений пользователя", e);
        }
        return tickets;
    }

    @Override
    public List<SupportTicket> findAll() {
        List<SupportTicket> tickets = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tickets.add(mapTicket(resultSet));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки обращений", e);
        }
        return tickets;
    }

    @Override
    public List<SupportTicket> findByStatus(TicketStatus status) {
        if (status == null) {
            return findAll();
        }
        List<SupportTicket> tickets = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_STATUS)) {
            statement.setString(1, status.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tickets.add(mapTicket(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки обращений по статусу", e);
        }
        return tickets;
    }

    @Override
    public void updateStatus(Long id, TicketStatus status) {
        try (Connection connection = dataSource.getConnection()) {
            updateStatus(connection, id, status);
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка обновления статуса обращения", e);
        }
    }

    @Override
    public void updateStatus(Connection connection, Long id, TicketStatus status) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка обновления статуса обращения", e);
        }
    }

    @Override
    public void close(Long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_CLOSE)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка закрытия обращения", e);
        }
    }

    private SupportTicket mapTicket(ResultSet resultSet) throws SQLException {
        long userId = resultSet.getLong("user_id");
        User user = User.builder()
                .id(userId)
                .username(resultSet.getString("username"))
                .build();

        return SupportTicket.builder()
                .id(resultSet.getLong("id"))
                .userId(userId)
                .user(user)
                .subject(resultSet.getString("subject"))
                .status(TicketStatus.valueOf(resultSet.getString("status")))
                .createdAt(resultSet.getObject("created_at", LocalDateTime.class))
                .closedAt(resultSet.getObject("closed_at", LocalDateTime.class))
                .build();
    }
}
