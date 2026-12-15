package repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class WatchlistRepositoryImpl implements WatchlistRepository {

    private static final String SQL_ADD = "insert into watchlist (user_id, coin_id) values (?, ?) on conflict do nothing";
    private static final String SQL_REMOVE = "delete from watchlist where user_id = ? and coin_id = ?";
    private static final String SQL_EXISTS = "select exists (select 1 from watchlist where user_id = ? and coin_id = ?)";
    private static final String SQL_FIND_COIN_IDS = "select coin_id from watchlist where user_id = ?";

    private final DataSource dataSource;

    public WatchlistRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void add(Long userId, Long coinId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_ADD)) {
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void remove(Long userId, Long coinId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_REMOVE)) {
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean exists(Long userId, Long coinId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_EXISTS)) {
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Set<Long> findCoinIds(Long userId) {
        Set<Long> coinIds = new HashSet<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_COIN_IDS)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    coinIds.add(resultSet.getLong("coin_id"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return coinIds;
    }
}
