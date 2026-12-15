package repository;

import exception.DatabaseException;
import model.Role;
import model.StoredFile;
import model.TicketMessage;
import model.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TicketMessageRepositoryImpl implements TicketMessageRepository {

    private static final String SQL_INSERT = "insert into ticket_messages (ticket_id, sender_id, file_id, text) values (?, ?, ?, ?) returning id, created_at";
    private static final String SQL_FIND_BY_TICKET = "select m.id, m.ticket_id, m.sender_id, m.file_id, m.text, m.created_at, u.username, u.role, f.original_name from ticket_messages m join users u on u.id = m.sender_id left join files f on f.id = m.file_id where m.ticket_id = ? order by m.id";
    private static final String SQL_FIND_AFTER = "select m.id, m.ticket_id, m.sender_id, m.file_id, m.text, m.created_at, u.username, u.role, f.original_name from ticket_messages m join users u on u.id = m.sender_id left join files f on f.id = m.file_id where m.ticket_id = ? and m.id > ? order by m.id";

    private final DataSource dataSource;

    public TicketMessageRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(TicketMessage message) {
        try (Connection connection = dataSource.getConnection()) {
            save(connection, message);
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения сообщения", e);
        }
    }

    @Override
    public void save(Connection connection, TicketMessage message) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, message.getTicketId());
            statement.setLong(2, message.getSenderId());
            statement.setObject(3, message.getFileId());
            statement.setString(4, message.getText());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    message.setId(resultSet.getLong("id"));
                    message.setCreatedAt(resultSet.getObject("created_at", LocalDateTime.class));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения сообщения", e);
        }
    }

    @Override
    public List<TicketMessage> findByTicket(Long ticketId) {
        List<TicketMessage> messages = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_TICKET)) {
            statement.setLong(1, ticketId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    messages.add(mapMessage(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки сообщений", e);
        }
        return messages;
    }

    @Override
    public List<TicketMessage> findAfter(Long ticketId, Long afterId) {
        List<TicketMessage> messages = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_AFTER)) {
            statement.setLong(1, ticketId);
            statement.setLong(2, afterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    messages.add(mapMessage(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки новых сообщений", e);
        }
        return messages;
    }

    private TicketMessage mapMessage(ResultSet resultSet) throws SQLException {
        Long fileId = resultSet.getObject("file_id", Long.class);

        User sender = User.builder()
                .id(resultSet.getLong("sender_id"))
                .username(resultSet.getString("username"))
                .role(Role.valueOf(resultSet.getString("role")))
                .build();

        StoredFile file = null;
        if (fileId != null) {
            file = StoredFile.builder()
                    .id(fileId)
                    .originalName(resultSet.getString("original_name"))
                    .build();
        }

        return TicketMessage.builder()
                .id(resultSet.getLong("id"))
                .ticketId(resultSet.getLong("ticket_id"))
                .senderId(resultSet.getLong("sender_id"))
                .fileId(fileId)
                .text(resultSet.getString("text"))
                .createdAt(resultSet.getObject("created_at", LocalDateTime.class))
                .sender(sender)
                .file(file)
                .build();
    }
}
