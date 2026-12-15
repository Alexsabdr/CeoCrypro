package repository;

import model.Trade;

import java.sql.Connection;
import java.util.List;

public interface TradeRepository {
    void save(Connection connection, Trade trade);
    List<Trade> findByUser(Long userId, int limit, int offset);
    long countByUser(Long userId);
    long count();
}
