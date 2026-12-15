package repository;

import model.Coin;
import model.Wallet;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WalletRepositoryImpl implements WalletRepository {
    private static final String SQL_FIND_BY_USER = "select w.user_id, w.coin_id, w.amount, c.id, c.symbol, c.name, c.description, c.icon_file_id, c.price, c.volatility, c.active from wallets w join coins c on c.id = w.coin_id where w.user_id = ? and w.amount > 0 order by c.symbol";
    private static final String SQL_FIND = "select user_id, coin_id, amount from wallets where user_id = ? and coin_id = ?";
    private static final String SQL_FIND_UPDATE = "select user_id, coin_id, amount from wallets where user_id = ? and coin_id = ? for update";
    private static final String SQL_UPSERT = "insert into wallets (user_id, coin_id, amount) values (?, ?, ?) on conflict (user_id, coin_id) do update set amount = excluded.amount";

    private final DataSource dataSource;

    public WalletRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }


    @Override
    public List<Wallet> findByUser(Long userId) {
        List<Wallet> wallets = new ArrayList<>();
        if (userId == null) return wallets;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    wallets.add(mapWallets(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return wallets;
    }

    @Override
    public Optional<Wallet> find(Long userId, Long coinId) {
        if (userId == null || coinId == null) return Optional.empty();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND)) {
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapWalletsSimple(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Wallet> findForUpdate(Connection connection, Long userId, Long coinId) {
        if (userId == null || coinId == null) return Optional.empty();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_UPDATE)) {
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapWalletsSimple(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void upsert(Connection connection, Long userId, Long coinId, BigDecimal amount) {
        try(PreparedStatement statement = connection.prepareStatement(SQL_UPSERT)){
            statement.setLong(1, userId);
            statement.setLong(2, coinId);
            statement.setBigDecimal(3, amount);
            statement.executeUpdate();
        }
        catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    private Wallet mapWallets(ResultSet resultSet) throws SQLException {
        return Wallet.builder()
                .userId(resultSet.getLong("user_id"))
                .coinId(resultSet.getLong("coin_id"))
                .amount(resultSet.getBigDecimal("amount"))
                .coin(Coin.builder()
                        .id(resultSet.getLong("id"))
                        .symbol(resultSet.getString("symbol"))
                        .name(resultSet.getString("name"))
                        .description(resultSet.getString("description"))
                        .iconFileId(resultSet.getObject("icon_file_id", Long.class))
                        .price(resultSet.getBigDecimal("price"))
                        .volatility(resultSet.getBigDecimal("volatility"))
                        .active(resultSet.getBoolean("active"))
                        .build())
                .build();
    }

    private Wallet mapWalletsSimple(ResultSet resultSet) throws SQLException {
        return Wallet.builder()
                .userId(resultSet.getLong("user_id"))
                .coinId(resultSet.getLong("coin_id"))
                .amount(resultSet.getBigDecimal("amount"))
                .build();
    }
}

