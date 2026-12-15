package repository;

import model.Coin;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CoinRepositoryImpl implements CoinRepository {

    private static final String SQL_INSERT = "insert into coins (symbol, name, description, price, volatility, active) values (?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_UPDATE = "update coins set symbol = ?, name = ?, description = ?, price = ?, volatility = ?, active = ? where id = ?";
    private static final String SQL_UPDATE_PRICE = "update coins set price = ? where id = ?";
    private static final String SQL_UPDATE_ICON = "update coins set icon_file_id = ? where id = ?";
    private static final String SQL_SELECT_ALL = "select id, symbol, name, description, icon_file_id, price, volatility, active from coins order by id";
    private static final String SQL_SELECT_BY_ACTIVE = "select id, symbol, name, description, icon_file_id, price, volatility, active from coins where active = ? order by id";
    private static final String SQL_SELECT_BY_ID = "select id, symbol, name, description, icon_file_id, price, volatility, active from coins where id = ?";
    private static final String SQL_SELECT_BY_Symbol = "select id, symbol, name, description, icon_file_id, price, volatility, active from coins where symbol = ?";
    private static final String SQL_DELETE = "delete from coins where id = ?";
    private static final String SQL_IS_USED = "select exists (select 1 from wallets where coin_id = ? and amount > 0) or exists (select 1 from trades where coin_id = ?) or exists (select 1 from positions where coin_id = ?) or exists (select 1 from p2p_offers where coin_id = ?)";

    private final DataSource dataSource;

    public CoinRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Coin> findAll() {
        List<Coin> coins = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_ALL)) {
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    coins.add(mapCoins(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return coins;
    }

    @Override
    public List<Coin> findActive(boolean active) {
        List<Coin> coins = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ACTIVE)) {
            statement.setBoolean(1, active);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    coins.add(mapCoins(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return coins;
    }

    @Override
    public Optional<Coin> findById(Long id) {
        if (id == null) return Optional.empty();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapCoins(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Coin> findById(Connection connection, Long id) {
        if (id == null) return Optional.empty();
        try (PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapCoins(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Coin> findBySymbol(String symbol) {
        if (symbol == null) return Optional.empty();
        try (Connection conection = dataSource.getConnection();
             PreparedStatement statement = conection.prepareStatement(SQL_SELECT_BY_Symbol)) {
            statement.setString(1, symbol);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapCoins(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Coin> findBySymbol(Connection connection, String symbol) {
        if (symbol == null || symbol.isBlank()) return Optional.empty();
        try (PreparedStatement statement = connection.prepareStatement(SQL_SELECT_BY_Symbol)) {
            statement.setString(1, symbol);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapCoins(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public void save(Coin coin) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setString(1, coin.getSymbol());
            statement.setString(2, coin.getName());
            statement.setString(3, coin.getDescription());
            statement.setBigDecimal(4, coin.getPrice());
            statement.setBigDecimal(5, coin.getVolatility());
            statement.setBoolean(6, coin.isActive());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    coin.setId(resultSet.getLong("id"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }


    }

    @Override
    public void update(Coin coin) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setString(1, coin.getSymbol());
            statement.setString(2, coin.getName());
            statement.setString(3, coin.getDescription());
            statement.setBigDecimal(4, coin.getPrice());
            statement.setBigDecimal(5, coin.getVolatility());
            statement.setBoolean(6, coin.isActive());
            statement.setLong(7, coin.getId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public void updatePrice(Long id, BigDecimal price) {
        if (id == null || price == null) return;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_PRICE)) {
            statement.setBigDecimal(1, price);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }


    }

    @Override
    public void updateIcon(Long id, Long fileId) {
        if (id == null || fileId == null) return;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_ICON)) {
            statement.setLong(1, fileId);
            statement.setLong(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void delete(Long id) {
        if (id == null) return;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_DELETE)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public boolean isUsed(Long id) {
        if (id == null) return false;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_IS_USED)) {
            statement.setLong(1, id);
            statement.setLong(2, id);
            statement.setLong(3, id);
            statement.setLong(4, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Coin mapCoins(ResultSet resultSet) throws SQLException {
        return Coin.builder()
                .id(resultSet.getLong("id"))
                .symbol(resultSet.getString("symbol"))
                .name(resultSet.getString("name"))
                .description(resultSet.getObject("description", String.class))
                .iconFileId(resultSet.getObject("icon_file_id", Long.class))
                .active(resultSet.getBoolean("active"))
                .price(resultSet.getBigDecimal("price"))
                .volatility(resultSet.getBigDecimal("volatility"))
                .build();
    }
}



