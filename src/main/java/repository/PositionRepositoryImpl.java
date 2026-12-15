package repository;

import exception.DatabaseException;
import model.Coin;
import model.Position;
import model.PositionSide;
import model.PositionStatus;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PositionRepositoryImpl implements PositionRepository {

    private static final String SQL_SELECT_WITH_COIN = "select p.id, p.user_id, p.coin_id, p.side, p.leverage, p.margin, p.entry_price, p.status, p.close_price, p.opened_at, p.closed_at, c.symbol, c.name, c.description, c.icon_file_id, c.price, c.volatility, c.active from positions p join coins c on c.id = p.coin_id";
    private static final String SQL_INSERT = "insert into positions (user_id, coin_id, side, leverage, margin, entry_price, status, close_price, opened_at, closed_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_WITH_COIN + " where p.id = ?";
    private static final String SQL_FIND_FOR_UPDATE = "select id, user_id, coin_id, side, leverage, margin, entry_price, status, close_price, opened_at, closed_at from positions where id = ? for update";
    private static final String SQL_UPDATE = "update positions set status = ?, close_price = ?, closed_at = ? where id = ? and status = 'OPEN'";
    private static final String SQL_FIND_ALL_OPEN = SQL_SELECT_WITH_COIN + " where p.status = 'OPEN' order by p.id";
    private static final String SQL_FIND_BY_USER_AND_STATUS = SQL_SELECT_WITH_COIN + " where p.user_id = ? and p.status = ? order by p.opened_at desc, p.id desc";
    private static final String SQL_FIND_CLOSED_BY_USER = SQL_SELECT_WITH_COIN + " where p.user_id = ? and p.status <> 'OPEN' order by p.closed_at desc, p.id desc limit ? offset ?";
    private static final String SQL_COUNT_OPEN = "select count(*) from positions where status = 'OPEN'";
    private static final String SQL_COUNT_CLOSED_BY_USER = "select count(*) from positions where user_id = ? and status <> 'OPEN'";

    private final DataSource dataSource;

    public PositionRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Position save(Connection connection, Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Позиция не может быть null");
        }
        LocalDateTime openedAt = position.getOpenedAt() != null
                ? position.getOpenedAt()
                : LocalDateTime.now();
        position.setOpenedAt(openedAt);

        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, position.getUserId());
            statement.setLong(2, position.getCoinId());
            statement.setString(3, position.getSide().name());
            statement.setInt(4, position.getLeverage());
            statement.setBigDecimal(5, position.getMargin());
            statement.setBigDecimal(6, position.getEntryPrice());
            statement.setString(7, position.getStatus().name());
            statement.setBigDecimal(8, position.getClosePrice());
            statement.setTimestamp(9, Timestamp.valueOf(openedAt));
            statement.setTimestamp(10, toTimestamp(position.getClosedAt()));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new IllegalStateException("Не удалось получить id после сохранения позиции");
                }
                position.setId(resultSet.getLong("id"));
            }
            return position;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения позиции", e);
        }
    }

    @Override
    public Optional<Position> findById(Long id) {
        if (id == null) return Optional.empty();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapPositionWithCoin(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка поиска позиции id=" + id, e);
        }
    }

    @Override
    public Optional<Position> findByIdForUpdate(Connection connection, Long id) {
        if (id == null) return Optional.empty();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_FOR_UPDATE)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapPositionSimple(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка блокировки позиции id=" + id, e);
        }
    }

    @Override
    public void update(Connection connection, Position position) {
        if (position == null || position.getId() == null || position.getStatus() == null) {
            throw new IllegalArgumentException("Некорректные данные позиции для обновления");
        }
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setString(1, position.getStatus().name());
            statement.setBigDecimal(2, position.getClosePrice());
            statement.setTimestamp(3, toTimestamp(position.getClosedAt()));
            statement.setLong(4, position.getId());

            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new IllegalStateException(
                        "Позиция id=" + position.getId() + " не найдена или уже не в статусе OPEN");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка обновления позиции id=" + position.getId(), e);
        }
    }

    @Override
    public List<Position> findAllOpen() {
        List<Position> positions = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_ALL_OPEN);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                positions.add(mapPositionWithCoin(resultSet));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения открытых позиций", e);
        }
        return positions;
    }

    @Override
    public long countOpen() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT_OPEN);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта открытых позиций", e);
        }
    }

    @Override
    public List<Position> findByUserAndStatus(Long userId, PositionStatus status) {
        List<Position> positions = new ArrayList<>();
        if (userId == null || status == null) return positions;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER_AND_STATUS)) {
            statement.setLong(1, userId);
            statement.setString(2, status.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    positions.add(mapPositionWithCoin(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения позиций пользователя id=" + userId, e);
        }
        return positions;
    }

    @Override
    public List<Position> findClosedByUser(Long userId, int limit, int offset) {
        List<Position> positions = new ArrayList<>();
        if (userId == null || limit <= 0 || offset < 0) return positions;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_CLOSED_BY_USER)) {
            statement.setLong(1, userId);
            statement.setInt(2, limit);
            statement.setInt(3, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    positions.add(mapPositionWithCoin(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения истории позиций пользователя id=" + userId, e);
        }
        return positions;
    }

    @Override
    public long countClosedByUser(Long userId) {
        if (userId == null) return 0L;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT_CLOSED_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта закрытых позиций пользователя id=" + userId, e);
        }
    }

    private Position mapPositionSimple(ResultSet rs) throws SQLException {
        return Position.builder()
                .id(rs.getLong("id"))
                .userId(rs.getLong("user_id"))
                .coinId(rs.getLong("coin_id"))
                .side(PositionSide.valueOf(rs.getString("side")))
                .leverage(rs.getInt("leverage"))
                .margin(rs.getBigDecimal("margin"))
                .entryPrice(rs.getBigDecimal("entry_price"))
                .status(PositionStatus.valueOf(rs.getString("status")))
                .closePrice(rs.getBigDecimal("close_price"))
                .openedAt(toLocalDateTime(rs.getTimestamp("opened_at")))
                .closedAt(toLocalDateTime(rs.getTimestamp("closed_at")))
                .build();
    }

    private Position mapPositionWithCoin(ResultSet rs) throws SQLException {
        Position position = mapPositionSimple(rs);
        position.setCoin(Coin.builder()
                .id(position.getCoinId())
                .symbol(rs.getString("symbol"))
                .name(rs.getString("name"))
                .description(rs.getString("description"))
                .iconFileId(rs.getObject("icon_file_id", Long.class))
                .price(rs.getBigDecimal("price"))
                .volatility(rs.getBigDecimal("volatility"))
                .active(rs.getBoolean("active"))
                .build());
        return position;
    }

    private static Timestamp toTimestamp(LocalDateTime value) {
        return value != null ? Timestamp.valueOf(value) : null;
    }

    private static LocalDateTime toLocalDateTime(Timestamp value) {
        return value != null ? value.toLocalDateTime() : null;
    }
}