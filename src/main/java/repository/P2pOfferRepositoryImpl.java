package repository;

import exception.DatabaseException;
import model.Coin;
import model.OfferStatus;
import model.P2pOffer;
import model.TradeSide;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class P2pOfferRepositoryImpl implements P2pOfferRepository {

    private static final String SQL_INSERT = "insert into p2p_offers (maker_id, coin_id, side, amount, price, status, created_at) values (?, ?, ?, ?, ?, ?, ?) returning id";
    private static final String SQL_FIND_FOR_UPDATE = "select id, maker_id, taker_id, coin_id, side, amount, price, status, created_at, completed_at from p2p_offers where id = ? for update";
    private static final String SQL_UPDATE = "update p2p_offers set taker_id = ?, status = ?, completed_at = ? where id = ? and status = 'OPEN'";
    private static final String SQL_SELECT_WITH_DETAILS = "select o.id, o.maker_id, o.taker_id, o.coin_id, o.side, o.amount, o.price, o.status, o.created_at, o.completed_at, u.username as maker_username, c.symbol as coin_symbol, c.name as coin_name, c.description as coin_description, c.icon_file_id as coin_icon_file_id, c.price as coin_price, c.volatility as coin_volatility, c.active as coin_active from p2p_offers o join users u on u.id = o.maker_id join coins c on c.id = o.coin_id";
    private static final String SQL_FIND_BY_USER = SQL_SELECT_WITH_DETAILS + " where o.maker_id = ? or o.taker_id = ? order by o.created_at desc, o.id desc limit ? offset ?";
    private static final String SQL_COUNT_BY_USER = "select count(*) from p2p_offers where maker_id = ? or taker_id = ?";

    private final DataSource dataSource;

    public P2pOfferRepositoryImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "DataSource не может быть null");
    }

    @Override
    public P2pOffer save(Connection connection, P2pOffer offer) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection не может быть null");
        }
        if (offer == null
                || offer.getMakerId() == null
                || offer.getCoinId() == null
                || offer.getSide() == null
                || offer.getAmount() == null
                || offer.getPrice() == null
                || offer.getStatus() == null) {
            throw new IllegalArgumentException("Обязательные поля P2P-оффера не могут быть null");
        }

        LocalDateTime createdAt = offer.getCreatedAt() != null ? offer.getCreatedAt() : LocalDateTime.now();
        offer.setCreatedAt(createdAt);

        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, offer.getMakerId());
            statement.setLong(2, offer.getCoinId());
            statement.setString(3, offer.getSide().name());
            statement.setBigDecimal(4, offer.getAmount());
            statement.setBigDecimal(5, offer.getPrice());
            statement.setString(6, offer.getStatus().name());
            statement.setTimestamp(7, toTimestamp(createdAt));

            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Не удалось получить id после сохранения P2P-оффера");
                }
                offer.setId(rs.getLong("id"));
                return offer;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка сохранения P2P-оффера", e);
        }
    }

    @Override
    public Optional<P2pOffer> findByIdForUpdate(Connection connection, Long id) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection не может быть null");
        }
        if (id == null) {
            return Optional.empty();
        }
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_FOR_UPDATE)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapSimple(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка блокировки P2P-оффера id=" + id, e);
        }
    }

    @Override
    public void update(Connection connection, P2pOffer offer) {
        if (connection == null) {
            throw new IllegalArgumentException("Connection не может быть null");
        }
        if (offer == null || offer.getId() == null || offer.getStatus() == null) {
            throw new IllegalArgumentException("Оффер, его id и статус не могут быть null");
        }
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setObject(1, offer.getTakerId(), Types.BIGINT);
            statement.setString(2, offer.getStatus().name());
            statement.setTimestamp(3, toTimestamp(offer.getCompletedAt()));
            statement.setLong(4, offer.getId());

            int updated = statement.executeUpdate();
            if (updated == 0) {
                throw new IllegalStateException("P2P-оффер id=" + offer.getId() + " уже не в статусе OPEN");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка обновления P2P-оффера id=" + offer.getId(), e);
        }
    }

    @Override
    public List<P2pOffer> findOpenOffers(Long coinId, TradeSide side, int limit, int offset) {
        if (limit <= 0 || offset < 0) {
            return List.of();
        }
        StringBuilder sql = new StringBuilder(SQL_SELECT_WITH_DETAILS).append(" where o.status = 'OPEN'");
        List<Object> params = new ArrayList<>();

        if (coinId != null) {
            sql.append(" and o.coin_id = ?");
            params.add(coinId);
        }
        if (side != null) {
            sql.append(" and o.side = ?");
            params.add(side.name());
        }
        sql.append(" order by o.created_at desc, o.id desc limit ? offset ?");
        params.add(limit);
        params.add(offset);

        List<P2pOffer> offers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bindParams(statement, params);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    offers.add(mapWithDetails(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки открытых P2P-офферов", e);
        }
        return offers;
    }

    @Override
    public long countOpenOffers(Long coinId, TradeSide side) {
        StringBuilder sql = new StringBuilder("select count(*) from p2p_offers o where o.status = 'OPEN'");
        List<Object> params = new ArrayList<>();

        if (coinId != null) {
            sql.append(" and o.coin_id = ?");
            params.add(coinId);
        }
        if (side != null) {
            sql.append(" and o.side = ?");
            params.add(side.name());
        }

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bindParams(statement, params);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта открытых P2P-офферов", e);
        }
    }

    @Override
    public List<P2pOffer> findByUser(Long userId, int limit, int offset) {
        if (userId == null || limit <= 0 || offset < 0) {
            return List.of();
        }
        List<P2pOffer> offers = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.setInt(3, limit);
            statement.setInt(4, offset);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    offers.add(mapWithDetails(rs));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка загрузки P2P-офферов пользователя id=" + userId, e);
        }
        return offers;
    }

    @Override
    public long countByUser(Long userId) {
        if (userId == null) {
            return 0L;
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_COUNT_BY_USER)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Ошибка подсчёта P2P-офферов пользователя id=" + userId, e);
        }
    }

    private void bindParams(PreparedStatement statement, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object param = params.get(i);
            int index = i + 1;
            if (param instanceof Long l) {
                statement.setLong(index, l);
            } else if (param instanceof Integer n) {
                statement.setInt(index, n);
            } else if (param instanceof String s) {
                statement.setString(index, s);
            } else {
                statement.setObject(index, param);
            }
        }
    }

    private P2pOffer mapSimple(ResultSet rs) throws SQLException {
        return P2pOffer.builder()
                .id(rs.getLong("id"))
                .makerId(rs.getLong("maker_id"))
                .takerId(rs.getObject("taker_id", Long.class))
                .coinId(rs.getLong("coin_id"))
                .side(TradeSide.valueOf(rs.getString("side")))
                .amount(rs.getBigDecimal("amount"))
                .price(rs.getBigDecimal("price"))
                .status(OfferStatus.valueOf(rs.getString("status")))
                .createdAt(toLocalDateTime(rs.getTimestamp("created_at")))
                .completedAt(toLocalDateTime(rs.getTimestamp("completed_at")))
                .build();
    }

    private P2pOffer mapWithDetails(ResultSet rs) throws SQLException {
        P2pOffer offer = mapSimple(rs);
        offer.setMakerUsername(rs.getString("maker_username"));
        offer.setCoin(Coin.builder()
                .id(rs.getLong("coin_id"))
                .symbol(rs.getString("coin_symbol"))
                .name(rs.getString("coin_name"))
                .description(rs.getObject("coin_description", String.class))
                .iconFileId(rs.getObject("coin_icon_file_id", Long.class))
                .price(rs.getBigDecimal("coin_price"))
                .volatility(rs.getBigDecimal("coin_volatility"))
                .active(rs.getBoolean("coin_active"))
                .build());
        return offer;
    }

    private Timestamp toTimestamp(LocalDateTime dateTime) {
        return dateTime == null ? null : Timestamp.valueOf(dateTime);
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}