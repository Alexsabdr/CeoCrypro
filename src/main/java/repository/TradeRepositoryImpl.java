package repository;

import model.Coin;
import model.Trade;
import model.TradeSide;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TradeRepositoryImpl implements TradeRepository {

    private static final String SQL_INSERT = "insert into trades (user_id, coin_id, side, amount, price, created_at) values (?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_FIND_BY_USER = "select t.id, t.user_id, t.coin_id, t.side, t.amount, t.price, t.created_at, c.symbol, c.name from trades t join coins c on c.id = t.coin_id where t.user_id = ? order by t.created_at desc limit ? offset ?";
    private static final String SQL_COUNT_BY_USER = "select count(*) from trades where user_id = ?";
    private static final String SQL_COUNT = "select count(*) from trades";

    private final DataSource dataSource;

    public TradeRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }


    @Override
    public void save(Connection connection, Trade trade) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, trade.getUserId());
            statement.setLong(2, trade.getCoinId());
            statement.setString(3, trade.getSide().name());
            statement.setBigDecimal(4, trade.getAmount());
            statement.setBigDecimal(5, trade.getPrice());
            statement.setLong(6, trade.getCreatedAt());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    trade.setId(resultSet.getLong("id"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public List<Trade> findByUser(Long userId, int limit, int offset) {
        List<Trade> trades = new ArrayList<>();
        if (userId == null) return trades;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            statement.setInt(2, limit);
            statement.setInt(3, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    trades.add(mapTrade(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return trades;
    }

    @Override
    public long countByUser(Long userId) {
        if (userId == null) return 0;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public long count() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Trade mapTrade(ResultSet resultSet) throws SQLException {
        return Trade.builder()
                .id(resultSet.getLong("id"))
                .userId(resultSet.getLong("user_id"))
                .coinId(resultSet.getLong("coin_id"))
                .side(TradeSide.valueOf(resultSet.getString("side")))
                .amount(resultSet.getBigDecimal("amount"))
                .price(resultSet.getBigDecimal("price"))
                .createdAt(resultSet.getLong("created_at"))
                .coin(Coin.builder()
                        .id(resultSet.getLong("coin_id"))
                        .symbol(resultSet.getString("symbol"))
                        .name(resultSet.getString("name"))
                        .build())
                .build();
    }
}
