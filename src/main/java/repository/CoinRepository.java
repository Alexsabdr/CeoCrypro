package repository;

import model.Coin;

import java.sql.Connection;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CoinRepository {
    List<Coin> findAll();
    List<Coin> findActive(boolean active);
    Optional<Coin> findById(Long id);
    Optional<Coin> findById(Connection connection, Long id);
    Optional<Coin> findBySymbol(String symbol);
    Optional<Coin> findBySymbol(Connection connection, String symbol);
    void save(Coin coin);
    void update(Coin coin);
    void updatePrice(Long id, BigDecimal price);
    void updateIcon(Long id, Long fileId);
    void delete(Long id);
    boolean isUsed(Long id);
}
