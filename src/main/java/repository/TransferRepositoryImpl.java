package repository;

import exception.DatabaseException;
import model.Coin;
import model.Transfer;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TransferRepositoryImpl implements TransferRepository {

    private static final String COLUMNS = "t.id, t.from_user_id, t.to_user_id, t.from_address, t.to_address, t.coin_id, t.amount, t.block_id, t.created_at";

    private static final String SQL_INSERT = "insert into transfers (from_user_id, to_user_id, from_address, to_address, coin_id, amount, created_at) values (?, ?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_FIND_ADDRESS = "select address from users where id = ?";
    private static final String SQL_FIND_USER_BY_ADDRESS = "select id from users where address = ?";
    private static final String SQL_SELECT_WITH_COIN = "select " + COLUMNS + ", c.symbol, c.name from transfers t join coins c on c.id = t.coin_id";
    private static final String SQL_FIND_BY_ADDRESS = SQL_SELECT_WITH_COIN + " where t.from_address = ? or t.to_address = ? order by t.id desc limit ?";
    private static final String SQL_FIND_PENDING = SQL_SELECT_WITH_COIN + " where t.block_id is null order by t.id asc limit ?";
    private static final String SQL_COUNT_PENDING = "select count(*) from transfers where block_id is null";
    private static final String SQL_FIND_PENDING_FOR_UPDATE = "select " + COLUMNS + " from transfers t where t.block_id is null order by t.id asc for update";
    private static final String SQL_FIND_BY_BLOCK = "select " + COLUMNS + " from transfers t where t.block_id = ? order by t.id asc";
    private static final String SQL_FIND_WITH_COIN_BY_BLOCK = SQL_SELECT_WITH_COIN + " where t.block_id = ? order by t.id asc";
    private static final String SQL_BIND = "update transfers set block_id = ? where id = any(?) and block_id is null";

    private final DataSource dataSource;

    public TransferRepositoryImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Transfer save(Connection connection, Transfer transfer) {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, transfer.getFromUserId());
            statement.setObject(2, transfer.getToUserId(), Types.BIGINT);
            statement.setString(3, transfer.getFromAddress());
            statement.setString(4, transfer.getToAddress());
            statement.setLong(5, transfer.getCoinId());
            statement.setBigDecimal(6, transfer.getAmount());
            statement.setLong(7, transfer.getCreatedAt());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    transfer.setId(rs.getLong("id"));
                }
                return transfer;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения перевода", e);
        }
    }

    @Override
    public Optional<String> findAddress(Long userId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_ADDRESS)) {
            statement.setLong(1, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString("address")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка получения адреса кошелька", e);
        }
    }

    @Override
    public Optional<Long> findUserIdByAddress(String address) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_USER_BY_ADDRESS)) {
            statement.setString(1, address);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("id")) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка поиска адреса", e);
        }
    }

    @Override
    public List<Transfer> findByAddress(String address, int limit) {
        List<Transfer> transfers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ADDRESS)) {
            statement.setString(1, address);
            statement.setString(2, address);
            statement.setInt(3, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    transfers.add(mapTransferWithCoin(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки переводов адреса", e);
        }
        return transfers;
    }

    @Override
    public List<Transfer> findPending(int limit) {
        List<Transfer> transfers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_PENDING)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    transfers.add(mapTransferWithCoin(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки неподтверждённых переводов", e);
        }
        return transfers;
    }

    @Override
    public long countPending() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT_PENDING);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта неподтверждённых переводов", e);
        }
    }

    @Override
    public List<Transfer> findPendingForUpdate(Connection connection) {
        List<Transfer> transfers = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_PENDING_FOR_UPDATE);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                transfers.add(mapTransfer(rs));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки неподтверждённых переводов", e);
        }
        return transfers;
    }

    @Override
    public List<Transfer> findByBlockId(Connection connection, Long blockId) {
        List<Transfer> transfers = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_BLOCK)) {
            statement.setLong(1, blockId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    transfers.add(mapTransfer(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки переводов блока", e);
        }
        return transfers;
    }

    @Override
    public List<Transfer> findWithCoinByBlockId(Long blockId) {
        if (blockId == null) {
            return List.of();
        }
        List<Transfer> transfers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_WITH_COIN_BY_BLOCK)) {
            statement.setLong(1, blockId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    transfers.add(mapTransferWithCoin(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки переводов блока", e);
        }
        return transfers;
    }

    @Override
    public void bindToBlock(Connection connection, Long blockId, List<Long> transferIds) {
        if (transferIds == null || transferIds.isEmpty()) {
            return;
        }
        try {
            Array idArray = connection.createArrayOf("bigint", transferIds.toArray());
            try (PreparedStatement statement = connection.prepareStatement(SQL_BIND)) {
                statement.setLong(1, blockId);
                statement.setArray(2, idArray);
                statement.executeUpdate();
            } finally {
                idArray.free();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка привязки переводов к блоку", e);
        }
    }

    private Transfer mapTransfer(ResultSet rs) throws SQLException {
        return Transfer.builder()
                .id(rs.getLong("id"))
                .fromUserId(rs.getLong("from_user_id"))
                .toUserId(rs.getObject("to_user_id", Long.class))
                .fromAddress(rs.getString("from_address"))
                .toAddress(rs.getString("to_address"))
                .coinId(rs.getLong("coin_id"))
                .amount(rs.getBigDecimal("amount"))
                .blockId(rs.getObject("block_id", Long.class))
                .createdAt(rs.getLong("created_at"))
                .build();
    }

    private Transfer mapTransferWithCoin(ResultSet rs) throws SQLException {
        Transfer transfer = mapTransfer(rs);
        transfer.setCoin(Coin.builder()
                .id(transfer.getCoinId())
                .symbol(rs.getString("symbol"))
                .name(rs.getString("name"))
                .build());
        return transfer;
    }
}
